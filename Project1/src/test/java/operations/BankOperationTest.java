package operations;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import org.mockito.Mock;
import org.mockito.InjectMocks;
import org.mockito.InOrder;
import org.mockito.junit.jupiter.MockitoExtension;

import database.DBConnection;
import exception.InvalidAccountException;
import exception.InsufficientBalanceException;

import java.sql.Statement;

import model.Account;
import model.Customer;
import model.SavingsAccount;
import model.CurrentAccount;

import java.util.UUID;

import org.mockito.ArgumentCaptor;

import java.util.List;
import java.time.LocalDateTime;

import model.Transaction;

@ExtendWith(MockitoExtension.class)
class BankOperationTest {

    @Mock
    private DBConnection db;

    @Mock
    private Connection connection;

    @Mock
    private PreparedStatement balanceStatement;

    @Mock
    private PreparedStatement transactionStatement;

    @Mock
    private PreparedStatement accountStatement;

    @Mock
    private ResultSet resultSet;
    
    @Mock
    private PreparedStatement customerStatement;

    @Mock
    private ResultSet generatedKeys;
    
    @Mock
    private PreparedStatement firstLockStatement;

    @Mock
    private PreparedStatement secondLockStatement;

    @Mock
    private ResultSet firstAccountResult;

    @Mock
    private ResultSet secondAccountResult;

    @InjectMocks
    private BankingOperations bank;
    
    private void mockAccountRow(
            ResultSet result,
            long accountNumber,
            int customerId,
            String accountType,
            BigDecimal balance) throws SQLException {

        when(result.next()).thenReturn(true);

        when(result.getLong("account_number"))
                .thenReturn(accountNumber);

        when(result.getInt("customer_id"))
                .thenReturn(customerId);

        when(result.getString("account_type"))
                .thenReturn(accountType);

        when(result.getBigDecimal("balance"))
                .thenReturn(balance);
    }
    
    private void mockTransferAccounts(
            BigDecimal firstBalance,
            BigDecimal secondBalance) throws SQLException {

        when(db.getConnection()).thenReturn(connection);

        when(connection.prepareStatement(
                contains("FOR UPDATE")))
                .thenReturn(
                        firstLockStatement,
                        secondLockStatement
                );

        when(firstLockStatement.executeQuery())
                .thenReturn(firstAccountResult);

        when(secondLockStatement.executeQuery())
                .thenReturn(secondAccountResult);

        mockAccountRow(
                firstAccountResult,
                1000L,
                1,
                "Savings",
                firstBalance
        );

        mockAccountRow(
                secondAccountResult,
                1001L,
                2,
                "Checkings",
                secondBalance
        );
    }
    
    private void mockSuccessfulTransferWrites()
            throws SQLException {

        when(connection.prepareStatement(
                contains("UPDATE accounts")))
                .thenReturn(balanceStatement);

        when(connection.prepareStatement(
                contains("INSERT INTO transactions")))
                .thenReturn(transactionStatement);

        when(balanceStatement.executeUpdate())
                .thenReturn(1);

        when(transactionStatement.executeUpdate())
                .thenReturn(1);
    }
    
    
    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {
            "0",
            "-100",
            "-0.01",
            "100.001",
            "0.001"
    })
    void shouldRejectInvalidDepositAmounts(String value) {

        // Arrange
        BigDecimal amount = value == null
                ? null
                : new BigDecimal(value);

        // Act and Assert
        assertThrows(IllegalArgumentException.class, () -> {
            bank.deposit(1000L, amount);
        });

        verifyNoInteractions(db);
    }
    
    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {
            "0",
            "-100",
            "-0.01",
            "100.001",
            "0.001"
    })
    void shouldRejectInvalidWithdrawalAmounts(String value) {

        BigDecimal amount = value == null
                ? null
                : new BigDecimal(value);

        assertThrows(IllegalArgumentException.class, () -> {
            bank.withdraw(1000L, amount);
        });

        verifyNoInteractions(db);
    }
    
    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {
            "0",
            "-100",
            "-0.01",
            "100.001",
            "0.001"
    })
    void shouldRejectInvalidTransferAmounts(String value) {

        BigDecimal amount = value == null
                ? null
                : new BigDecimal(value);

        assertThrows(IllegalArgumentException.class, () -> {
            bank.transferFunds(1000L, 1001L, amount);
        });

        verifyNoInteractions(db);
    }
    
    
    @Test
    void shouldDepositMoneySuccessfully() throws Exception {

        // Arrange
        long accountNumber = 1000L;
        BigDecimal amount = new BigDecimal("500.00");

        when(db.getConnection()).thenReturn(connection);

        when(connection.prepareStatement(
                contains("UPDATE accounts")))
                .thenReturn(balanceStatement);

        when(connection.prepareStatement(
                contains("INSERT INTO transactions")))
                .thenReturn(transactionStatement);

        when(balanceStatement.executeUpdate()).thenReturn(1);
        when(transactionStatement.executeUpdate()).thenReturn(1);

        // Act
        bank.deposit(accountNumber, amount);

        // Assert
        verify(connection).setAutoCommit(false);

        verify(balanceStatement).setBigDecimal(1, amount);
        verify(balanceStatement).setLong(2, accountNumber);
        verify(balanceStatement).executeUpdate();

        verify(transactionStatement).setLong(1, accountNumber);
        verify(transactionStatement).setString(2, "DEPOSIT");
        verify(transactionStatement).setBigDecimal(3, amount);
        verify(transactionStatement).setString(4, null);
        verify(transactionStatement).executeUpdate();

        verify(connection).commit();
        verify(connection, never()).rollback();
        verify(connection).close();
    }
    
    @Test
    void shouldRejectDepositForNonexistentAccount()
            throws Exception {

        // Arrange
        long accountNumber = 9999L;
        BigDecimal amount = new BigDecimal("500.00");

        when(db.getConnection()).thenReturn(connection);

        when(connection.prepareStatement(
                contains("UPDATE accounts")))
                .thenReturn(balanceStatement);

        when(balanceStatement.executeUpdate()).thenReturn(0);

        // Act and Assert
        assertThrows(InvalidAccountException.class, () -> {
            bank.deposit(accountNumber, amount);
        });

        verify(connection).rollback();
        verify(connection, never()).commit();

        verifyNoInteractions(transactionStatement);
    }
    
    @Test
    void shouldRollbackWhenDepositTransactionFails()
            throws Exception {

        // Arrange
        BigDecimal amount = new BigDecimal("500.00");

        when(db.getConnection()).thenReturn(connection);

        when(connection.prepareStatement(
                contains("UPDATE accounts")))
                .thenReturn(balanceStatement);

        when(connection.prepareStatement(
                contains("INSERT INTO transactions")))
                .thenReturn(transactionStatement);

        when(balanceStatement.executeUpdate()).thenReturn(1);

        when(transactionStatement.executeUpdate())
                .thenThrow(new SQLException("Insert failed"));

        // Act and Assert
        assertThrows(IllegalStateException.class, () -> {
            bank.deposit(1000L, amount);
        });

        verify(balanceStatement).executeUpdate();
        verify(transactionStatement).executeUpdate();

        verify(connection).rollback();
        verify(connection, never()).commit();
    }
    
    @Test
    void shouldHandleDatabaseConnectionFailure()
            throws Exception {

        // Arrange
        when(db.getConnection())
                .thenThrow(new SQLException("Connection failed"));

        // Act and Assert
        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> bank.deposit(
                        1000L,
                        new BigDecimal("500.00")
                )
        );

        assertEquals(
                "Unable to complete deposit",
                exception.getMessage()
        );

        assertInstanceOf(
                SQLException.class,
                exception.getCause()
        );

        verifyNoInteractions(connection);
    }
    
    @Test
    void shouldWithdrawMoneySuccessfully() throws Exception {

        // Arrange
        long accountNumber = 1000L;
        BigDecimal amount = new BigDecimal("250.00");

        when(db.getConnection()).thenReturn(connection);

        when(connection.prepareStatement(
                contains("UPDATE accounts")))
                .thenReturn(balanceStatement);

        when(connection.prepareStatement(
                contains("INSERT INTO transactions")))
                .thenReturn(transactionStatement);

        when(balanceStatement.executeUpdate()).thenReturn(1);
        when(transactionStatement.executeUpdate()).thenReturn(1);

        // Act
        bank.withdraw(accountNumber, amount);

        // Assert
        verify(connection).setAutoCommit(false);

        verify(balanceStatement).setBigDecimal(1, amount);
        verify(balanceStatement).setLong(2, accountNumber);
        verify(balanceStatement).setBigDecimal(3, amount);
        verify(balanceStatement).executeUpdate();

        verify(transactionStatement).setLong(1, accountNumber);
        verify(transactionStatement).setString(2, "WITHDRAWAL");
        verify(transactionStatement).setBigDecimal(3, amount);
        verify(transactionStatement).setString(4, null);
        verify(transactionStatement).executeUpdate();

        verify(connection).commit();
        verify(connection, never()).rollback();
        verify(connection).close();
    }
    
    
    @Test
    void shouldRejectWithdrawalWithInsufficientFunds()
            throws Exception {

        // Arrange
        long accountNumber = 1000L;
        BigDecimal amount = new BigDecimal("5000.00");

        when(db.getConnection()).thenReturn(connection);

        when(connection.prepareStatement(
                contains("UPDATE accounts")))
                .thenReturn(balanceStatement);

        when(balanceStatement.executeUpdate()).thenReturn(0);

        when(connection.prepareStatement(
                contains("SELECT account_number FROM accounts")))
                .thenReturn(accountStatement);

        when(accountStatement.executeQuery())
                .thenReturn(resultSet);

        when(resultSet.next()).thenReturn(true);

        // Act and Assert
        assertThrows(InsufficientBalanceException.class, () -> {
            bank.withdraw(accountNumber, amount);
        });

        verify(accountStatement).setLong(1, accountNumber);
        verify(accountStatement).executeQuery();

        verify(connection).rollback();
        verify(connection, never()).commit();

        verifyNoInteractions(transactionStatement);
    }
    
    @Test
    void shouldRejectWithdrawalForNonexistentAccount()
            throws Exception {

        // Arrange
        long accountNumber = 9999L;
        BigDecimal amount = new BigDecimal("500.00");

        when(db.getConnection()).thenReturn(connection);

        when(connection.prepareStatement(
                contains("UPDATE accounts")))
                .thenReturn(balanceStatement);

        when(balanceStatement.executeUpdate()).thenReturn(0);

        when(connection.prepareStatement(
                contains("SELECT account_number FROM accounts")))
                .thenReturn(accountStatement);

        when(accountStatement.executeQuery())
                .thenReturn(resultSet);

        when(resultSet.next()).thenReturn(false);

        // Act and Assert
        assertThrows(InvalidAccountException.class, () -> {
            bank.withdraw(accountNumber, amount);
        });

        verify(accountStatement).setLong(1, accountNumber);
        verify(accountStatement).executeQuery();

        verify(connection).rollback();
        verify(connection, never()).commit();

        verifyNoInteractions(transactionStatement);
    }
    
    @Test
    void shouldRollbackWhenWithdrawalTransactionFails()
            throws Exception {

        // Arrange
        BigDecimal amount = new BigDecimal("250.00");

        when(db.getConnection()).thenReturn(connection);

        when(connection.prepareStatement(
                contains("UPDATE accounts")))
                .thenReturn(balanceStatement);

        when(connection.prepareStatement(
                contains("INSERT INTO transactions")))
                .thenReturn(transactionStatement);

        when(balanceStatement.executeUpdate()).thenReturn(1);

        when(transactionStatement.executeUpdate())
                .thenThrow(new SQLException("Insert failed"));

        // Act and Assert
        assertThrows(IllegalStateException.class, () -> {
            bank.withdraw(1000L, amount);
        });

        verify(balanceStatement).executeUpdate();
        verify(transactionStatement).executeUpdate();

        verify(connection).rollback();
        verify(connection, never()).commit();
    }
    
    @Test
    void shouldRollbackWhenWithdrawalUpdateFails()
            throws Exception {

        // Arrange
        BigDecimal amount = new BigDecimal("250.00");

        when(db.getConnection()).thenReturn(connection);

        when(connection.prepareStatement(
                contains("UPDATE accounts")))
                .thenReturn(balanceStatement);

        when(balanceStatement.executeUpdate())
                .thenThrow(new SQLException("Update failed"));

        // Act and Assert
        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> bank.withdraw(1000L, amount)
        );

        assertInstanceOf(
                SQLException.class,
                exception.getCause()
        );

        verify(connection).rollback();
        verify(connection, never()).commit();

        verifyNoInteractions(transactionStatement);
    }
    
    @Test
    void shouldExecuteWithdrawalOperationsInCorrectOrder()
            throws Exception {

        // Arrange
        BigDecimal amount = new BigDecimal("250.00");

        when(db.getConnection()).thenReturn(connection);

        when(connection.prepareStatement(
                contains("UPDATE accounts")))
                .thenReturn(balanceStatement);

        when(connection.prepareStatement(
                contains("INSERT INTO transactions")))
                .thenReturn(transactionStatement);

        when(balanceStatement.executeUpdate()).thenReturn(1);
        when(transactionStatement.executeUpdate()).thenReturn(1);

        // Act
        bank.withdraw(1000L, amount);

        // Assert
        InOrder order = inOrder(
                connection,
                balanceStatement,
                transactionStatement
        );

        order.verify(connection).setAutoCommit(false);
        order.verify(balanceStatement).executeUpdate();
        order.verify(transactionStatement).executeUpdate();
        order.verify(connection).commit();
        order.verify(connection).close();
    }
    
    @Test
    void shouldCreateCustomerSuccessfully() throws Exception {

        // Arrange
        String name = "Javier";
        String email = "javier@example.com";
        String phone = "1234567890";

        when(db.getConnection()).thenReturn(connection);

        when(connection.prepareStatement(
                contains("INSERT INTO customers"),
                eq(Statement.RETURN_GENERATED_KEYS)))
                .thenReturn(customerStatement);

        when(customerStatement.executeUpdate()).thenReturn(1);

        when(customerStatement.getGeneratedKeys())
                .thenReturn(generatedKeys);

        when(generatedKeys.next()).thenReturn(true);
        when(generatedKeys.getInt(1)).thenReturn(10);

        // Act
        Customer customer = bank.createCustomer(name, email, phone);

        // Assert
        assertNotNull(customer);
        assertEquals(10, customer.getId());
        assertEquals(name, customer.getName());
        assertEquals(email, customer.getEmail());
        assertEquals(phone, customer.getPhone());

        verify(customerStatement).setString(1, name);
        verify(customerStatement).setString(2, email);
        verify(customerStatement).setString(3, phone);

        verify(customerStatement).executeUpdate();
        verify(customerStatement).getGeneratedKeys();
        verify(connection).close();
    }
    
    @Test
    void shouldRejectInvalidCustomerInformation() {

        assertThrows(IllegalArgumentException.class, () -> {
            bank.createCustomer(
                    "Javier",
                    "invalidemail",
                    "1234567890"
            );
        });

        verifyNoInteractions(db);
    }
    
    @Test
    void shouldHandleFailedCustomerInsertion() throws Exception {

        when(db.getConnection()).thenReturn(connection);

        when(connection.prepareStatement(
                contains("INSERT INTO customers"),
                eq(Statement.RETURN_GENERATED_KEYS)))
                .thenReturn(customerStatement);

        when(customerStatement.executeUpdate()).thenReturn(0);

        assertThrows(IllegalStateException.class, () -> {
            bank.createCustomer(
                    "Javier",
                    "javier@example.com",
                    "1234567890"
            );
        });

        verify(customerStatement, never()).getGeneratedKeys();
        verify(connection).close();
    }
    
    @Test
    void shouldHandleMissingGeneratedCustomerId() throws Exception {

        when(db.getConnection()).thenReturn(connection);

        when(connection.prepareStatement(
                contains("INSERT INTO customers"),
                eq(Statement.RETURN_GENERATED_KEYS)))
                .thenReturn(customerStatement);

        when(customerStatement.executeUpdate()).thenReturn(1);

        when(customerStatement.getGeneratedKeys())
                .thenReturn(generatedKeys);

        when(generatedKeys.next()).thenReturn(false);

        assertThrows(IllegalStateException.class, () -> {
            bank.createCustomer(
                    "Javier",
                    "javier@example.com",
                    "1234567890"
            );
        });

        verify(generatedKeys, never()).getInt(1);
        verify(connection).close();
    }
    
    @ParameterizedTest
    @ValueSource(strings = {"Savings", "Checkings"})
    void shouldCreateAccountSuccessfully(String accountType)
            throws Exception {

        // Arrange
        int customerId = 1;
        long accountNumber = 1000L;

        when(db.getConnection()).thenReturn(connection);

        // Simulate customer existence check
        when(connection.prepareStatement(
                contains("Select customer_id from customers")))
                .thenReturn(customerStatement);

        when(customerStatement.executeQuery())
                .thenReturn(resultSet);

        when(resultSet.next()).thenReturn(true);

        // Simulate account insertion
        when(connection.prepareStatement(
                contains("INSERT INTO accounts"),
                eq(Statement.RETURN_GENERATED_KEYS)))
                .thenReturn(accountStatement);

        when(accountStatement.executeUpdate()).thenReturn(1);

        when(accountStatement.getGeneratedKeys())
                .thenReturn(generatedKeys);

        when(generatedKeys.next()).thenReturn(true);
        when(generatedKeys.getLong(1)).thenReturn(accountNumber);

        // Act
        Account account = bank.createAccount(
                customerId, accountType
        );

        // Assert
        assertNotNull(account);
        assertEquals(customerId, account.getCustomerId());
        assertEquals(accountNumber, account.getAccountId());
        assertEquals(accountType, account.getAccountType());
        assertEquals(BigDecimal.ZERO, account.getBalance());

        if ("Savings".equals(accountType)) {
            assertInstanceOf(SavingsAccount.class, account);
        } else {
            assertInstanceOf(CurrentAccount.class, account);
        }

        verify(customerStatement).setInt(1, customerId);

        verify(accountStatement).setInt(1, customerId);
        verify(accountStatement).setString(2, accountType);
        verify(accountStatement).executeUpdate();

        verify(db, times(2)).getConnection();
    }
    
    @Test
    void shouldRejectAccountCreationForNonexistentCustomer()
            throws Exception {

        when(db.getConnection()).thenReturn(connection);

        when(connection.prepareStatement(
                contains("Select customer_id from customers")))
                .thenReturn(customerStatement);

        when(customerStatement.executeQuery())
                .thenReturn(resultSet);

        when(resultSet.next()).thenReturn(false);

        assertThrows(InvalidAccountException.class, () -> {
            bank.createAccount(999, "Savings");
        });

        verifyNoInteractions(accountStatement);

        verify(db, times(1)).getConnection();
    }
    
    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "Investment", "Unknown"})
    void shouldRejectInvalidAccountType(String accountType)
            throws Exception {

        when(db.getConnection()).thenReturn(connection);

        when(connection.prepareStatement(
                contains("Select customer_id from customers")))
                .thenReturn(customerStatement);

        when(customerStatement.executeQuery())
                .thenReturn(resultSet);

        when(resultSet.next()).thenReturn(true);

        assertThrows(IllegalArgumentException.class, () -> {
            bank.createAccount(1, accountType);
        });

        verifyNoInteractions(accountStatement);

        verify(db, times(1)).getConnection();
    }
    
    @Test
    void shouldRetrieveExistingCustomer() throws Exception {

        // Arrange
        when(db.getConnection()).thenReturn(connection);

        when(connection.prepareStatement(
                contains("Select * from customers")))
                .thenReturn(customerStatement);

        when(customerStatement.executeQuery())
                .thenReturn(resultSet);

        when(resultSet.next()).thenReturn(true);

        when(resultSet.getInt("customer_id")).thenReturn(1);

        when(resultSet.getString("customer_name"))
                .thenReturn("Javier");

        when(resultSet.getString("email"))
                .thenReturn("javier@example.com");

        when(resultSet.getString("phone"))
                .thenReturn("1234567890");

        // Act
        Customer customer = bank.getCustomerById(1);

        // Assert
        assertNotNull(customer);
        assertEquals(1, customer.getId());
        assertEquals("Javier", customer.getName());
        assertEquals("javier@example.com", customer.getEmail());
        assertEquals("1234567890", customer.getPhone());

        verify(customerStatement).setInt(1, 1);
        verify(customerStatement).executeQuery();

        verify(resultSet).close();
        verify(customerStatement).close();
        verify(connection).close();
    }
    
    @Test
    void shouldRejectNonexistentCustomer() throws Exception {

        when(db.getConnection()).thenReturn(connection);

        when(connection.prepareStatement(
                contains("Select * from customers")))
                .thenReturn(customerStatement);

        when(customerStatement.executeQuery())
                .thenReturn(resultSet);

        when(resultSet.next()).thenReturn(false);

        assertThrows(InvalidAccountException.class, () -> {
            bank.getCustomerById(999);
        });

        verify(customerStatement).setInt(1, 999);

        verify(resultSet, never()).getInt("customer_id");

        verify(connection).close();
    }
    
    @ParameterizedTest
    @ValueSource(strings = {"Savings", "Checkings"})
    void shouldRetrieveExistingAccount(String accountType)
            throws Exception {

        BigDecimal balance = new BigDecimal("1500.00");

        when(db.getConnection()).thenReturn(connection);

        when(connection.prepareStatement(
                contains("SELECT * FROM accounts")))
                .thenReturn(accountStatement);

        when(accountStatement.executeQuery())
                .thenReturn(resultSet);

        when(resultSet.next()).thenReturn(true);

        when(resultSet.getLong("account_number"))
                .thenReturn(1000L);

        when(resultSet.getInt("customer_id"))
                .thenReturn(1);

        when(resultSet.getString("account_type"))
                .thenReturn(accountType);

        when(resultSet.getBigDecimal("balance"))
                .thenReturn(balance);

        // Act
        Account account = bank.getAccountById(1000L);

        // Assert
        assertNotNull(account);
        assertEquals(1000L, account.getAccountId());
        assertEquals(1, account.getCustomerId());
        assertEquals(accountType, account.getAccountType());
        assertEquals(balance, account.getBalance());

        if ("Savings".equals(accountType)) {
            assertInstanceOf(SavingsAccount.class, account);
        } else {
            assertInstanceOf(CurrentAccount.class, account);
        }

        verify(accountStatement).setLong(1, 1000L);
        verify(accountStatement).executeQuery();
        verify(connection).close();
    }
    
    @Test
    void shouldRejectNonexistentAccount() throws Exception {

        when(db.getConnection()).thenReturn(connection);

        when(connection.prepareStatement(
                contains("SELECT * FROM accounts")))
                .thenReturn(accountStatement);

        when(accountStatement.executeQuery())
                .thenReturn(resultSet);

        when(resultSet.next()).thenReturn(false);

        assertThrows(InvalidAccountException.class, () -> {
            bank.getAccountById(9999L);
        });

        verify(accountStatement).setLong(1, 9999L);
        verify(connection).close();
    }
    
    @Test
    void shouldRejectUnknownAccountTypeFromDatabase()
            throws Exception {

        when(db.getConnection()).thenReturn(connection);

        when(connection.prepareStatement(
                contains("SELECT * FROM accounts")))
                .thenReturn(accountStatement);

        when(accountStatement.executeQuery())
                .thenReturn(resultSet);

        when(resultSet.next()).thenReturn(true);

        when(resultSet.getLong("account_number"))
                .thenReturn(1000L);

        when(resultSet.getInt("customer_id"))
                .thenReturn(1);

        when(resultSet.getString("account_type"))
                .thenReturn("Unknown");

        when(resultSet.getBigDecimal("balance"))
                .thenReturn(BigDecimal.ZERO);

        assertThrows(IllegalStateException.class, () -> {
            bank.getAccountById(1000L);
        });

        verify(connection).close();
    }
    
    @Test
    void shouldRetrieveAccountBalance() throws Exception {

        // Arrange
        BigDecimal expectedBalance = new BigDecimal("2500.75");

        when(db.getConnection()).thenReturn(connection);

        when(connection.prepareStatement(
                contains("SELECT * FROM accounts")))
                .thenReturn(accountStatement);

        when(accountStatement.executeQuery())
                .thenReturn(resultSet);

        when(resultSet.next()).thenReturn(true);

        when(resultSet.getLong("account_number"))
                .thenReturn(1000L);

        when(resultSet.getInt("customer_id"))
                .thenReturn(1);

        when(resultSet.getString("account_type"))
                .thenReturn("Savings");

        when(resultSet.getBigDecimal("balance"))
                .thenReturn(expectedBalance);

        // Act
        BigDecimal balance = bank.getBalance(1000L);

        // Assert
        assertEquals(expectedBalance, balance);

        verify(accountStatement).setLong(1, 1000L);
        verify(accountStatement).executeQuery();
    }
    
    @Test
    void shouldTransferFundsSuccessfully() throws Exception {

        // Arrange
        mockTransferAccounts(
                new BigDecimal("1000.00"),
                new BigDecimal("500.00")
        );

        mockSuccessfulTransferWrites();

        BigDecimal amount = new BigDecimal("250.00");

        // Act
        bank.transferFunds(1000L, 1001L, amount);

        // Assert
        verify(connection).setAutoCommit(false);

        verify(firstLockStatement).setLong(1, 1000L);
        verify(secondLockStatement).setLong(1, 1001L);

        // Verify both balance updates
        InOrder order = inOrder(balanceStatement);

        order.verify(balanceStatement)
                .setBigDecimal(1, new BigDecimal("750.00"));

        order.verify(balanceStatement).setLong(2, 1000L);
        order.verify(balanceStatement).executeUpdate();

        order.verify(balanceStatement)
                .setBigDecimal(1, new BigDecimal("750.00"));

        order.verify(balanceStatement).setLong(2, 1001L);
        order.verify(balanceStatement).executeUpdate();

        // Verify both transaction records
        verify(transactionStatement).setLong(1, 1000L);
        verify(transactionStatement).setLong(1, 1001L);

        verify(transactionStatement, times(2))
                .setString(2, "TRANSFER");

        verify(transactionStatement, times(2))
                .setBigDecimal(3, amount);

        verify(transactionStatement, times(2))
                .executeUpdate();

        verify(connection).commit();
        verify(connection, never()).rollback();
        verify(connection).close();
    }
    
    @Test
    void shouldRejectTransferToSameAccount() {

        BigDecimal amount = new BigDecimal("250.00");

        assertThrows(IllegalArgumentException.class, () -> {
            bank.transferFunds(1000L, 1000L, amount);
        });

        verifyNoInteractions(db);
    }
    
    @Test
    void shouldRejectTransferWithInsufficientFunds()
            throws Exception {

        // Arrange
        mockTransferAccounts(
                new BigDecimal("100.00"),
                new BigDecimal("500.00")
        );

        BigDecimal amount = new BigDecimal("250.00");

        // Act and Assert
        assertThrows(InsufficientBalanceException.class, () -> {
            bank.transferFunds(1000L, 1001L, amount);
        });

        verify(connection).rollback();
        verify(connection, never()).commit();

        verifyNoInteractions(balanceStatement);
        verifyNoInteractions(transactionStatement);
    }
    
    @Test
    void shouldRejectTransferFromNonexistentAccount()
            throws Exception {

        when(db.getConnection()).thenReturn(connection);

        when(connection.prepareStatement(
                contains("FOR UPDATE")))
                .thenReturn(firstLockStatement);

        when(firstLockStatement.executeQuery())
                .thenReturn(firstAccountResult);

        when(firstAccountResult.next()).thenReturn(false);

        assertThrows(InvalidAccountException.class, () -> {
            bank.transferFunds(
                    1000L,
                    1001L,
                    new BigDecimal("250.00")
            );
        });

        verify(connection).rollback();
        verify(connection, never()).commit();

        verifyNoInteractions(secondLockStatement);
        verifyNoInteractions(balanceStatement);
        verifyNoInteractions(transactionStatement);
    }
    
    @Test
    void shouldRejectTransferToNonexistentAccount()
            throws Exception {

        when(db.getConnection()).thenReturn(connection);

        when(connection.prepareStatement(
                contains("FOR UPDATE")))
                .thenReturn(
                        firstLockStatement,
                        secondLockStatement
                );

        when(firstLockStatement.executeQuery())
                .thenReturn(firstAccountResult);

        when(secondLockStatement.executeQuery())
                .thenReturn(secondAccountResult);

        mockAccountRow(
                firstAccountResult,
                1000L,
                1,
                "Savings",
                new BigDecimal("1000.00")
        );

        when(secondAccountResult.next()).thenReturn(false);

        assertThrows(InvalidAccountException.class, () -> {
            bank.transferFunds(
                    1000L,
                    1001L,
                    new BigDecimal("250.00")
            );
        });

        verify(connection).rollback();
        verify(connection, never()).commit();

        verifyNoInteractions(balanceStatement);
        verifyNoInteractions(transactionStatement);
    }
    
    @Test
    void shouldRollbackWhenReceiverBalanceUpdateFails()
            throws Exception {

        mockTransferAccounts(
                new BigDecimal("1000.00"),
                new BigDecimal("500.00")
        );

        when(connection.prepareStatement(
                contains("UPDATE accounts")))
                .thenReturn(balanceStatement);

        when(balanceStatement.executeUpdate())
                .thenReturn(1, 0);

        assertThrows(IllegalStateException.class, () -> {
            bank.transferFunds(
                    1000L,
                    1001L,
                    new BigDecimal("250.00")
            );
        });

        verify(balanceStatement, times(2)).executeUpdate();

        verify(connection).rollback();
        verify(connection, never()).commit();

        verifyNoInteractions(transactionStatement);
    }
    
    @Test
    void shouldRollbackWhenSecondTransactionRecordFails()
            throws Exception {

        mockTransferAccounts(
                new BigDecimal("1000.00"),
                new BigDecimal("500.00")
        );

        when(connection.prepareStatement(
                contains("UPDATE accounts")))
                .thenReturn(balanceStatement);

        when(connection.prepareStatement(
                contains("INSERT INTO transactions")))
                .thenReturn(transactionStatement);

        when(balanceStatement.executeUpdate())
                .thenReturn(1);

        when(transactionStatement.executeUpdate())
                .thenReturn(1)
                .thenThrow(new SQLException("Insert failed"));

        assertThrows(IllegalStateException.class, () -> {
            bank.transferFunds(
                    1000L,
                    1001L,
                    new BigDecimal("250.00")
            );
        });

        verify(balanceStatement, times(2)).executeUpdate();

        verify(transactionStatement, times(2)).executeUpdate();

        verify(connection).rollback();
        verify(connection, never()).commit();
    }
    
    @Test
    void shouldUseSameReferenceForBothTransferRecords()
            throws Exception {

        mockTransferAccounts(
                new BigDecimal("1000.00"),
                new BigDecimal("500.00")
        );

        mockSuccessfulTransferWrites();

        bank.transferFunds(
                1000L,
                1001L,
                new BigDecimal("250.00")
        );

        ArgumentCaptor<String> referenceCaptor =
                ArgumentCaptor.forClass(String.class);

        verify(transactionStatement, times(2))
                .setString(eq(4), referenceCaptor.capture());

        String firstReference =
                referenceCaptor.getAllValues().get(0);

        String secondReference =
                referenceCaptor.getAllValues().get(1);

        assertNotNull(firstReference);
        assertNotNull(secondReference);

        assertEquals(firstReference, secondReference);

        assertDoesNotThrow(() -> {
            UUID.fromString(firstReference);
        });
    }
    
    @Test
    void shouldLockAccountsInAscendingOrder()
            throws Exception {

        mockTransferAccounts(
                new BigDecimal("1000.00"),
                new BigDecimal("500.00")
        );

        mockSuccessfulTransferWrites();

        // Higher account number is the sender
        bank.transferFunds(
                1001L,
                1000L,
                new BigDecimal("250.00")
        );

        InOrder lockOrder = inOrder(
                firstLockStatement,
                secondLockStatement
        );

        lockOrder.verify(firstLockStatement)
                .setLong(1, 1000L);

        lockOrder.verify(firstLockStatement)
                .executeQuery();

        lockOrder.verify(secondLockStatement)
                .setLong(1, 1001L);

        lockOrder.verify(secondLockStatement)
                .executeQuery();

        // Verify correct balances despite reversed lock order
        InOrder updateOrder = inOrder(balanceStatement);

        updateOrder.verify(balanceStatement)
                .setBigDecimal(1, new BigDecimal("250.00"));

        updateOrder.verify(balanceStatement)
                .setLong(2, 1001L);

        updateOrder.verify(balanceStatement).executeUpdate();

        updateOrder.verify(balanceStatement)
                .setBigDecimal(1, new BigDecimal("1250.00"));

        updateOrder.verify(balanceStatement)
                .setLong(2, 1000L);

        updateOrder.verify(balanceStatement).executeUpdate();

        verify(connection).commit();
        verify(connection, never()).rollback();
    }
    
    @Test
    void shouldRetrieveMultipleTransactions() throws Exception {

        // Arrange
        LocalDateTime firstDate =
                LocalDateTime.of(2026, 12, 16, 10, 30);

        LocalDateTime secondDate = firstDate.plusHours(1);

        when(db.getConnection()).thenReturn(connection);

        when(connection.prepareStatement(
                contains("Select * from transactions")))
                .thenReturn(transactionStatement);

        when(transactionStatement.executeQuery())
                .thenReturn(resultSet);

        when(resultSet.next())
                .thenReturn(true, true, false);

        when(resultSet.getInt("transaction_id"))
                .thenReturn(1, 2);

        when(resultSet.getLong("account_number"))
                .thenReturn(1000L, 1000L);

        when(resultSet.getString("transaction_type"))
                .thenReturn("DEPOSIT", "WITHDRAWAL");

        when(resultSet.getBigDecimal("amount"))
                .thenReturn(
                        new BigDecimal("500.00"),
                        new BigDecimal("200.00")
                );

        when(resultSet.getString("transaction_reference"))
                .thenReturn(null, null);

        when(resultSet.getObject(
                "transaction_date", LocalDateTime.class))
                .thenReturn(firstDate, secondDate);

        // Act
        List<Transaction> transactions =
                bank.getTransactionHistory(1000L);

        // Assert
        assertNotNull(transactions);
        assertEquals(2, transactions.size());

        Transaction first = transactions.get(0);
        Transaction second = transactions.get(1);

        assertEquals(1, first.getTransactionId());
        assertEquals(1000L, first.getAccountNumber());
        assertEquals("DEPOSIT", first.getTransactionType());
        assertEquals(new BigDecimal("500.00"), first.getAmount());
        assertEquals(firstDate, first.getTransactionDate());
        assertNull(first.getTransactionRef());

        assertEquals(2, second.getTransactionId());
        assertEquals(1000L, second.getAccountNumber());
        assertEquals("WITHDRAWAL", second.getTransactionType());
        assertEquals(new BigDecimal("200.00"), second.getAmount());
        assertEquals(secondDate, second.getTransactionDate());
        assertNull(second.getTransactionRef());

        verify(transactionStatement).setLong(1, 1000L);
        verify(transactionStatement).executeQuery();

        verify(resultSet, times(3)).next();

        verify(resultSet).close();
        verify(transactionStatement).close();
        verify(connection).close();
    }
    
    
    @Test
    void shouldRetrieveSingleTransferTransaction()
            throws Exception {

        LocalDateTime date =
                LocalDateTime.of(2026, 12, 16, 10, 30);

        String reference = UUID.randomUUID().toString();

        when(db.getConnection()).thenReturn(connection);

        when(connection.prepareStatement(
                contains("Select * from transactions")))
                .thenReturn(transactionStatement);

        when(transactionStatement.executeQuery())
                .thenReturn(resultSet);

        when(resultSet.next()).thenReturn(true, false);

        when(resultSet.getInt("transaction_id"))
                .thenReturn(1);

        when(resultSet.getLong("account_number"))
                .thenReturn(1000L);

        when(resultSet.getString("transaction_type"))
                .thenReturn("TRANSFER");

        when(resultSet.getBigDecimal("amount"))
                .thenReturn(new BigDecimal("250.00"));

        when(resultSet.getString("transaction_reference"))
                .thenReturn(reference);

        when(resultSet.getObject(
                "transaction_date", LocalDateTime.class))
                .thenReturn(date);

        // Act
        List<Transaction> transactions =
                bank.getTransactionHistory(1000L);

        // Assert
        assertEquals(1, transactions.size());

        Transaction transaction = transactions.get(0);

        assertEquals(1, transaction.getTransactionId());
        assertEquals(1000L, transaction.getAccountNumber());
        assertEquals("TRANSFER", transaction.getTransactionType());
        assertEquals(new BigDecimal("250.00"), transaction.getAmount());
        assertEquals(reference, transaction.getTransactionRef());
        assertEquals(date, transaction.getTransactionDate());

        verify(resultSet, times(2)).next();
    }
    
    
    
    @Test
    void shouldReturnEmptyTransactionHistory()
            throws Exception {

        when(db.getConnection()).thenReturn(connection);

        when(connection.prepareStatement(
                contains("Select * from transactions")))
                .thenReturn(transactionStatement);

        when(transactionStatement.executeQuery())
                .thenReturn(resultSet);

        when(resultSet.next()).thenReturn(false);

        // Act
        List<Transaction> transactions =
                bank.getTransactionHistory(1000L);

        // Assert
        assertNotNull(transactions);
        assertTrue(transactions.isEmpty());

        verify(resultSet).next();

        verify(resultSet, never())
                .getInt("transaction_id");

        verify(connection).close();
    }
    
    
    @Test
    void shouldHandleTransactionHistoryQueryFailure()
            throws Exception {

        when(db.getConnection()).thenReturn(connection);

        when(connection.prepareStatement(
                contains("Select * from transactions")))
                .thenReturn(transactionStatement);

        when(transactionStatement.executeQuery())
                .thenThrow(new SQLException("Query failed"));

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> bank.getTransactionHistory(1000L)
        );

        assertInstanceOf(
                SQLException.class,
                exception.getCause()
        );

        verify(transactionStatement).close();
        verify(connection).close();

        verifyNoInteractions(resultSet);
    }
    
    
    @Test
    void shouldRetrieveMultipleCustomerAccounts()
            throws Exception {

        // Arrange
        when(db.getConnection()).thenReturn(connection);

        when(connection.prepareStatement(
                contains("FROM accounts")))
                .thenReturn(accountStatement);

        when(accountStatement.executeQuery())
                .thenReturn(resultSet);

        when(resultSet.next())
                .thenReturn(true, true, false);

        when(resultSet.getLong("account_number"))
                .thenReturn(1000L, 1001L);

        when(resultSet.getInt("customer_id"))
                .thenReturn(1, 1);

        when(resultSet.getString("account_type"))
                .thenReturn("Savings", "Checkings");

        when(resultSet.getBigDecimal("balance"))
                .thenReturn(
                        new BigDecimal("1500.00"),
                        new BigDecimal("750.00")
                );

        // Act
        List<Account> accounts =
                bank.getAccountsByCustomerId(1);

        // Assert
        assertNotNull(accounts);
        assertEquals(2, accounts.size());

        Account savings = accounts.get(0);
        Account checkings = accounts.get(1);

        assertInstanceOf(SavingsAccount.class, savings);
        assertEquals(1000L, savings.getAccountId());
        assertEquals(1, savings.getCustomerId());
        assertEquals("Savings", savings.getAccountType());
        assertEquals(
                new BigDecimal("1500.00"),
                savings.getBalance()
        );

        assertInstanceOf(CurrentAccount.class, checkings);
        assertEquals(1001L, checkings.getAccountId());
        assertEquals(1, checkings.getCustomerId());
        assertEquals("Checkings", checkings.getAccountType());
        assertEquals(
                new BigDecimal("750.00"),
                checkings.getBalance()
        );

        verify(accountStatement).setInt(1, 1);
        verify(accountStatement).executeQuery();

        verify(resultSet, times(3)).next();

        verify(resultSet).close();
        verify(accountStatement).close();
        verify(connection).close();
    }
    
    
    @Test
    void shouldReturnEmptyCustomerAccountList()
            throws Exception {

        when(db.getConnection()).thenReturn(connection);

        when(connection.prepareStatement(
                contains("FROM accounts")))
                .thenReturn(accountStatement);

        when(accountStatement.executeQuery())
                .thenReturn(resultSet);

        when(resultSet.next()).thenReturn(false);

        // Act
        List<Account> accounts =
                bank.getAccountsByCustomerId(1);

        // Assert
        assertNotNull(accounts);
        assertTrue(accounts.isEmpty());

        verify(accountStatement).setInt(1, 1);

        verify(resultSet).next();

        verify(resultSet, never())
                .getLong("account_number");

        verify(connection).close();
    }
    
    
    @Test
    void shouldRejectUnknownCustomerAccountType()
            throws Exception {

        when(db.getConnection()).thenReturn(connection);

        when(connection.prepareStatement(
                contains("FROM accounts")))
                .thenReturn(accountStatement);

        when(accountStatement.executeQuery())
                .thenReturn(resultSet);

        when(resultSet.next()).thenReturn(true);

        when(resultSet.getLong("account_number"))
                .thenReturn(1000L);

        when(resultSet.getInt("customer_id"))
                .thenReturn(1);

        when(resultSet.getString("account_type"))
                .thenReturn("Investment");

        when(resultSet.getBigDecimal("balance"))
                .thenReturn(BigDecimal.ZERO);

        assertThrows(IllegalStateException.class, () -> {
            bank.getAccountsByCustomerId(1);
        });

        verify(connection).close();
        verify(accountStatement).close();
        verify(resultSet).close();
    }
    
    @Test
    void shouldHandleCustomerAccountsQueryFailure()
            throws Exception {

        when(db.getConnection()).thenReturn(connection);

        when(connection.prepareStatement(
                contains("FROM accounts")))
                .thenReturn(accountStatement);

        when(accountStatement.executeQuery())
                .thenThrow(new SQLException("Query failed"));

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> bank.getAccountsByCustomerId(1)
        );

        assertInstanceOf(
                SQLException.class,
                exception.getCause()
        );

        verify(accountStatement).close();
        verify(connection).close();

        verifyNoInteractions(resultSet);
    }
        
    

}