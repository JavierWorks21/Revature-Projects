package operations;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Statement;
import java.sql.SQLException;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import database.TestDBConnection;
import exception.InvalidAccountException;
import exception.InsufficientBalanceException;

import model.Account;
import model.Customer;
import model.Transaction;
import model.SavingsAccount;
import model.CurrentAccount;

class BankingOperationIntegrationTest {

    private TestDBConnection db;
    private BankingOperations bank;

    @BeforeEach
    void setUp() throws SQLException {

        db = new TestDBConnection();
        bank = new BankingOperations(db);

        cleanDatabase();
    }

    @AfterEach
    void tearDown() throws SQLException {

        cleanDatabase();
    }

    private void cleanDatabase() throws SQLException {

        try (Connection connection = db.getConnection();
             Statement statement = connection.createStatement()) {

            if (!"banking_system_test".equals(
                    connection.getCatalog())) {

                throw new SQLException(
                        "Cannot clean a non-test database"
                );
            }

            statement.executeUpdate("DELETE FROM transactions");
            statement.executeUpdate("DELETE FROM accounts");
            statement.executeUpdate("DELETE FROM customers");
        }
    }

    private Customer createTestCustomer() {

        return bank.createCustomer(
                "Test Customer",
                "test@example.com",
                "5551234567"
        );
    }

    private Account createTestAccount() throws Exception {

        Customer customer = createTestCustomer();

        return bank.createAccount(
                customer.getId(),
                "Savings"
        );
    }

    private void assertBalance(
            long accountNumber,
            String expectedBalance) throws Exception {

        BigDecimal expected = new BigDecimal(expectedBalance);
        BigDecimal actual = bank.getBalance(accountNumber);

        assertEquals(0, expected.compareTo(actual));
    }
    
    
    @Test
    void shouldConnectToTestDatabase() throws SQLException {

        try (Connection connection = db.getConnection()) {

            assertNotNull(connection);
            assertFalse(connection.isClosed());
            assertTrue(connection.isValid(2));

            assertEquals(
                    "banking_system_test",
                    connection.getCatalog()
            );
        }
    }
    
    @Test
    void shouldPersistCustomerInDatabase() throws Exception {

        // Arrange and Act
        Customer created = createTestCustomer();

        // Retrieve from actual database
        Customer retrieved = bank.getCustomerById(
                created.getId()
        );

        // Assert
        assertTrue(created.getId() > 0);

        assertEquals(created.getId(), retrieved.getId());
        assertEquals("Test Customer", retrieved.getName());
        assertEquals("test@example.com", retrieved.getEmail());
        assertEquals("5551234567", retrieved.getPhone());
    }
    
    @Test
    void shouldPersistAccountInDatabase() throws Exception {

        Customer customer = createTestCustomer();

        Account created = bank.createAccount(
                customer.getId(),
                "Savings"
        );

        Account retrieved = bank.getAccountById(
                created.getAccountId()
        );

        assertTrue(created.getAccountId() > 0);

        assertEquals(
                created.getAccountId(),
                retrieved.getAccountId()
        );

        assertEquals(
                customer.getId(),
                retrieved.getCustomerId()
        );

        assertEquals("Savings", retrieved.getAccountType());

        assertInstanceOf(SavingsAccount.class, retrieved);

        assertBalance(created.getAccountId(), "0.00");
    }
    
    
    @Test
    void shouldRejectDuplicateCustomerEmail() {

        createTestCustomer();

        assertThrows(IllegalStateException.class, () -> {

            bank.createCustomer(
                    "Another Customer",
                    "test@example.com",
                    "5559876543"
            );
        });
    }
    
    
    @Test
    void shouldDepositMoneyIntoDatabaseAccount()
            throws Exception {

        // Arrange
        Account account = createTestAccount();

        long accountNumber = account.getAccountId();

        // Act
        bank.deposit(
                accountNumber,
                new BigDecimal("500.00")
        );

        // Assert
        assertBalance(accountNumber, "500.00");

        List<Transaction> transactions =
                bank.getTransactionHistory(accountNumber);

        assertEquals(1, transactions.size());

        Transaction transaction = transactions.get(0);

        assertEquals("DEPOSIT", transaction.getTransactionType());

        assertEquals(
                new BigDecimal("500.00"),
                transaction.getAmount()
        );

        assertEquals(
                accountNumber,
                transaction.getAccountNumber()
        );

        assertNull(transaction.getTransactionRef());
    }
    
    
    @Test
    void shouldAccumulateMultipleDeposits()
            throws Exception {

        Account account = createTestAccount();

        long accountNumber = account.getAccountId();

        bank.deposit(
                accountNumber,
                new BigDecimal("500.00")
        );

        bank.deposit(
                accountNumber,
                new BigDecimal("250.75")
        );

        assertBalance(accountNumber, "750.75");

        assertEquals(
                2,
                bank.getTransactionHistory(accountNumber).size()
        );
    }
    
    
    @Test
    void shouldWithdrawMoneyFromDatabaseAccount()
            throws Exception {

        Account account = createTestAccount();

        long accountNumber = account.getAccountId();

        // Arrange
        bank.deposit(
                accountNumber,
                new BigDecimal("1000.00")
        );

        // Act
        bank.withdraw(
                accountNumber,
                new BigDecimal("375.25")
        );

        // Assert
        assertBalance(accountNumber, "624.75");

        List<Transaction> transactions =
                bank.getTransactionHistory(accountNumber);

        assertEquals(2, transactions.size());

        Transaction withdrawal = transactions.stream()
                .filter(t -> "WITHDRAWAL".equals(
                        t.getTransactionType()))
                .findFirst()
                .orElseThrow();

        assertEquals(
                new BigDecimal("375.25"),
                withdrawal.getAmount()
        );
    }
    
    
    @Test
    void shouldPreserveBalanceWhenWithdrawalFails()
            throws Exception {

        Account account = createTestAccount();

        long accountNumber = account.getAccountId();

        bank.deposit(
                accountNumber,
                new BigDecimal("100.00")
        );

        assertThrows(InsufficientBalanceException.class, () -> {

            bank.withdraw(
                    accountNumber,
                    new BigDecimal("500.00")
            );
        });

        assertBalance(accountNumber, "100.00");

        // Only the original deposit should exist
        assertEquals(
                1,
                bank.getTransactionHistory(accountNumber).size()
        );
    }
    
    
    @Test
    void shouldAllowWithdrawalOfEntireBalance()
            throws Exception {

        Account account = createTestAccount();

        long accountNumber = account.getAccountId();

        bank.deposit(
                accountNumber,
                new BigDecimal("100.00")
        );

        bank.withdraw(
                accountNumber,
                new BigDecimal("100.00")
        );

        assertBalance(accountNumber, "0.00");
    }
    
    
    @Test
    void shouldTransferFundsBetweenDatabaseAccounts()
            throws Exception {

        Customer customer = createTestCustomer();

        Account sender = bank.createAccount(
                customer.getId(),
                "Savings"
        );

        Account receiver = bank.createAccount(
                customer.getId(),
                "Checkings"
        );

        long senderId = sender.getAccountId();
        long receiverId = receiver.getAccountId();

        // Arrange
        bank.deposit(senderId, new BigDecimal("1000.00"));
        bank.deposit(receiverId, new BigDecimal("500.00"));

        // Act
        bank.transferFunds(
                senderId,
                receiverId,
                new BigDecimal("250.00")
        );

        // Assert
        assertBalance(senderId, "750.00");
        assertBalance(receiverId, "750.00");

        BigDecimal totalBalance = bank.getBalance(senderId)
                .add(bank.getBalance(receiverId));

        assertEquals(
                0,
                new BigDecimal("1500.00").compareTo(totalBalance)
        );
    }
    
    
    
    @Test
    void shouldPreserveBothBalancesWhenTransferFails()
            throws Exception {

        Customer customer = createTestCustomer();

        Account sender = bank.createAccount(
                customer.getId(),
                "Savings"
        );

        Account receiver = bank.createAccount(
                customer.getId(),
                "Checkings"
        );

        long senderId = sender.getAccountId();
        long receiverId = receiver.getAccountId();

        bank.deposit(senderId, new BigDecimal("100.00"));
        bank.deposit(receiverId, new BigDecimal("500.00"));

        assertThrows(InsufficientBalanceException.class, () -> {

            bank.transferFunds(
                    senderId,
                    receiverId,
                    new BigDecimal("250.00")
            );
        });

        assertBalance(senderId, "100.00");
        assertBalance(receiverId, "500.00");

        assertEquals(
                1,
                bank.getTransactionHistory(senderId).size()
        );

        assertEquals(
                1,
                bank.getTransactionHistory(receiverId).size()
        );
    }
    
    
    
    @Test
    void shouldPersistMatchingTransferReferences()
            throws Exception {

        Customer customer = createTestCustomer();

        Account sender = bank.createAccount(
                customer.getId(),
                "Savings"
        );

        Account receiver = bank.createAccount(
                customer.getId(),
                "Checkings"
        );

        long senderId = sender.getAccountId();
        long receiverId = receiver.getAccountId();

        bank.deposit(senderId, new BigDecimal("1000.00"));

        bank.transferFunds(
                senderId,
                receiverId,
                new BigDecimal("250.00")
        );

        Transaction senderTransaction =
                bank.getTransactionHistory(senderId)
                        .stream()
                        .filter(t -> "TRANSFER".equals(
                                t.getTransactionType()))
                        .findFirst()
                        .orElseThrow();

        Transaction receiverTransaction =
                bank.getTransactionHistory(receiverId)
                        .stream()
                        .filter(t -> "TRANSFER".equals(
                                t.getTransactionType()))
                        .findFirst()
                        .orElseThrow();

        assertNotNull(senderTransaction.getTransactionRef());

        assertEquals(
                senderTransaction.getTransactionRef(),
                receiverTransaction.getTransactionRef()
        );

        assertEquals(
                new BigDecimal("250.00"),
                senderTransaction.getAmount()
        );

        assertEquals(
                new BigDecimal("250.00"),
                receiverTransaction.getAmount()
        );

        assertEquals(
                senderId,
                senderTransaction.getAccountNumber()
        );

        assertEquals(
                receiverId,
                receiverTransaction.getAccountNumber()
        );
    }
    
    
    @Test
    void shouldRollbackPartialTransferWhenReceiverOverflows()
            throws Exception {

        // Verify the database rejects out-of-range values
        try (Connection connection = db.getConnection();
             Statement statement = connection.createStatement();
             java.sql.ResultSet result =
                     statement.executeQuery("SELECT @@SESSION.sql_mode")) {

            assertTrue(result.next());

            String sqlMode = result.getString(1);

            assertTrue(
                    sqlMode.contains("STRICT_TRANS_TABLES")
                    || sqlMode.contains("STRICT_ALL_TABLES"),
                    "This test requires strict SQL mode"
            );
        }

        Customer customer = createTestCustomer();

        Account sender = bank.createAccount(
                customer.getId(),
                "Savings"
        );

        Account receiver = bank.createAccount(
                customer.getId(),
                "Checkings"
        );

        long senderId = sender.getAccountId();
        long receiverId = receiver.getAccountId();

        bank.deposit(
                senderId,
                new BigDecimal("100.00")
        );

        bank.deposit(
                receiverId,
                new BigDecimal("9999999999.99")
        );

        // Receiver cannot accept another $50
        assertThrows(IllegalStateException.class, () -> {

            bank.transferFunds(
                    senderId,
                    receiverId,
                    new BigDecimal("50.00")
            );
        });

        // Sender's subtraction should have been rolled back
        assertBalance(senderId, "100.00");

        assertBalance(receiverId, "9999999999.99");

        assertEquals(
                1,
                bank.getTransactionHistory(senderId).size()
        );

        assertEquals(
                1,
                bank.getTransactionHistory(receiverId).size()
        );
    }
    
    
    @Test
    void shouldRetrieveAllCustomerAccounts()
            throws Exception {

        Customer customer = createTestCustomer();

        bank.createAccount(customer.getId(), "Savings");
        bank.createAccount(customer.getId(), "Checkings");

        List<Account> accounts =
                bank.getAccountsByCustomerId(customer.getId());

        assertEquals(2, accounts.size());

        assertTrue(accounts.stream().anyMatch(
                account -> account instanceof SavingsAccount
        ));

        assertTrue(accounts.stream().anyMatch(
                account -> account instanceof CurrentAccount
        ));

        assertTrue(accounts.stream().allMatch(
                account -> account.getCustomerId()
                        == customer.getId()
        ));
    }
    
    
    
    @Test
    void shouldReturnEmptyHistoryForNewAccount()
            throws Exception {

        Account account = createTestAccount();

        List<Transaction> transactions =
                bank.getTransactionHistory(account.getAccountId());

        assertNotNull(transactions);
        assertTrue(transactions.isEmpty());
    }
    
    
    
    
    
    
    
    
    
    
    
    
}