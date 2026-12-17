package operations;


import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import database.DBConnection;
import exception.InsufficientBalanceException;
import exception.InvalidAccountException;
import model.Account;
import model.CurrentAccount;
import model.Customer;
import model.SavingsAccount;
import model.Transaction;

public class BankingOperations implements BankOperations{
	
//	private final List<Customer> customers = new ArrayList<>();
//	private final List<Account> accounts =  new ArrayList<>();
	
	private final DBConnection db;

	public BankingOperations() {
	    this(new DBConnection());
	}

	public BankingOperations(DBConnection db) {
	    this.db = db;
	}
	
	
	
	

	@Override
	public Customer createCustomer(String name, String email, String phone) {		
		
		if (name == null || name.isBlank()) {
	        throw new IllegalArgumentException("Invalid customer name");
	    }

	    Customer customer = new Customer(name, email, phone);
	    
	    String sql = """
	    			INSERT INTO customers(customer_name, email, phone) 
	    			VALUES(?, ?, ?)
	    			""";
	    
	    try(
	    		Connection conn = db.getConnection();
	    		PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
	    		
	    		){
	    	
	    	ps.setString(1, customer.getName());
	    	ps.setString(2, customer.getEmail());
	    	ps.setString(3, customer.getPhone());
	    	
	    	int rowsAffected = ps.executeUpdate();
	    	
	    	if(rowsAffected != 1) {
	    		throw new SQLException("Customer creation failed");
	    	}
	    	
	    	try(ResultSet rs = ps.getGeneratedKeys()){
	    		if(rs.next()) {
	    			customer.setId(rs.getInt(1));
	    		} else {
	    			throw new SQLException("Customer ID not generated");
	    		}
	    	}
	    
	    }catch(SQLException e) {
	    	throw new IllegalStateException("Unable to create customer", e);
	    }
	    
//	    customers.add(customer);
		return customer;
	}

	
	public Account createAccount(int customerId, String accountType) throws InvalidAccountException  {
		
		// 1. Verify customer exists in MySQL
        if (!customerExists(customerId)) {
            throw new InvalidAccountException(
                "Customer does not exist"
            );
        }
			
		Account account;
		
		if("Savings".equalsIgnoreCase(accountType)) {
			
			account = new SavingsAccount(customerId);
			
		} else if("Checkings".equalsIgnoreCase(accountType)){
			
			account = new CurrentAccount(customerId);
			
		} else {
			
			throw new IllegalArgumentException("Invalid Account type given");
			
		}
		
		String sql = """
			    	INSERT INTO accounts (customer_id, account_type)
			    	VALUES (?, ?)
			    	""";

	        // 3. Connect to database
	        try (Connection conn = db.getConnection();
	             PreparedStatement ps = conn.prepareStatement(
	                 sql, Statement.RETURN_GENERATED_KEYS)) {

	            // 4. Bind parameters
	            ps.setInt(1, customerId);
	            ps.setString(2, account.getAccountType());

	            // 5. Execute INSERT
	            int rowsAffected = ps.executeUpdate();

	            if (rowsAffected != 1) {
	                throw new SQLException(
	                    "Account could not be created"
	                );
	            }

	            // 6. Retrieve generated account number
	            try (ResultSet rs = ps.getGeneratedKeys()) {

	                if (rs.next()) {
	                    account.setAccountId(rs.getLong(1));
	                } else {
	                    throw new SQLException(
	                        "Account number not generated"
	                    );
	                }
	            }

	        // 7. Temporarily maintain existing ArrayList
//	        accounts.add(account);

	        return account;

	    }catch(SQLException e) {
	    	
			throw new IllegalStateException("Unable to create account", e);
			
		}

	}
	

	@Override
	public Customer getCustomerById(int customerId) throws InvalidAccountException {	
		
		String sql = """
				Select * from customers
				where customer_id = ?
				""";
		
		try(
				Connection conn = db.getConnection();
				PreparedStatement ps = conn.prepareStatement(sql);
				){
			
			ps.setInt(1, customerId);
			
			
			try(ResultSet rs =  ps.executeQuery();){
				
				if(rs.next()) {
					int id = rs.getInt("customer_id");
					String name = rs.getString("customer_name");
					String email = rs.getString("email");
					String phone = rs.getString("phone");
					
					
					
					
					Customer foundCustomer = new Customer(name, email, phone);
					foundCustomer.setId(id);
					
					return foundCustomer;
				}
				
				throw new InvalidAccountException("Customer does not exist");
					
			}
			
		} catch (SQLException e) {
			throw new IllegalStateException("Unable to retrive customer from database", e);
		}
		
	}
	
	
	@Override
	public Account getAccountById(long accountNumber) throws InvalidAccountException {
		
		String sql = """
		        SELECT * FROM accounts
		        WHERE account_number = ?
		        """;
		
		try(
				Connection conn = db.getConnection();
				PreparedStatement ps = conn.prepareStatement(sql);
				){
			
			ps.setLong(1, accountNumber);
			
			
			
			try(
				ResultSet rs = ps.executeQuery();
					){
				if(rs.next()) {
					
					long accountNum = rs.getLong("account_number");
					int customerId = rs.getInt("customer_id");
					String accountType = rs.getString("account_type");
					BigDecimal balance = rs.getBigDecimal("balance");
					
					Account account;
					
					if("Savings".equalsIgnoreCase(accountType)) {
						
						account = new SavingsAccount(customerId);
						
						
					} else if ("Checkings".equalsIgnoreCase(accountType)) {
						
						account = new CurrentAccount(customerId);
						
					} else {
						throw new IllegalStateException("Unknown account type");
					}
					
					account.setAccountId(accountNum);
					account.setBalance(balance);
					
					return account;
					
				}
				
				throw new InvalidAccountException("Account does not exist");
			} 
			
		} catch (SQLException e) {
			throw new IllegalStateException("Unable to retrive account from database", e);
		}
		
	}
	
	
	@Override
	public BigDecimal getBalance(long accountNum)
	        throws InvalidAccountException {

	    return getAccountById(accountNum).getBalance();
	}
	
	private Account getAccountForUpdate(
	        Connection conn, long accountNumber
	) throws SQLException, InvalidAccountException {

	    String sql = """
	            SELECT * FROM accounts
	            WHERE account_number = ?
	            FOR UPDATE
	            """;

	    try (PreparedStatement ps = conn.prepareStatement(sql)) {

	        ps.setLong(1, accountNumber);

	        try (ResultSet rs = ps.executeQuery()) {

	            if (rs.next()) {

	                long accountNum = rs.getLong("account_number");
	                int customerId = rs.getInt("customer_id");
	                String accountType = rs.getString("account_type");
	                BigDecimal balance = rs.getBigDecimal("balance");

	                Account account;

	                if ("Savings".equalsIgnoreCase(accountType)) {

	                    account = new SavingsAccount(customerId);

	                } else if ("Checkings".equalsIgnoreCase(accountType)) {

	                    account = new CurrentAccount(customerId);

	                } else {

	                    throw new IllegalStateException(
	                            "Unknown account type: " + accountType
	                    );
	                }

	                account.setAccountId(accountNum);
	                account.setBalance(balance);

	                return account;
	            }

	            throw new InvalidAccountException(
	                    "Account " + accountNumber + " could not be found"
	            );
	        }
	    }
	}
	
	@Override
	public List<Account> getAccountsByCustomerId(int customerId) throws SQLException {
		List<Account> accounts = new ArrayList<>();
		
		String sql = """
				SELECT * 
				FROM accounts
				WHERE customer_id = ?
				ORDER BY account_number;
				""";
		
		
		try(
				Connection conn = db.getConnection();
				PreparedStatement ps = conn.prepareStatement(sql)
				){
			
			ps.setInt(1, customerId);
			
			try(ResultSet rs = ps.executeQuery();){
				while(rs.next()) {
					long accountNum = rs.getLong("account_number");
	                int customerIden = rs.getInt("customer_id");
	                String accountType = rs.getString("account_type");
	                BigDecimal balance = rs.getBigDecimal("balance");

	                Account account;

	                if ("Savings".equalsIgnoreCase(accountType)) {

	                    account = new SavingsAccount(customerIden);

	                } else if ("Checkings".equalsIgnoreCase(accountType)) {

	                    account = new CurrentAccount(customerIden);

	                } else {

	                    throw new IllegalStateException(
	                            "Unknown account type: " + accountType
	                    );
	                }

	                account.setAccountId(accountNum);
	                account.setBalance(balance);
	                
	                accounts.add(account);
				}
			}
			
			return accounts;
			
			
			
		} catch (SQLException e) {
			throw new IllegalStateException(
	                "Unable to retrieve customer accounts", e
	        );
		}

	}
	
	
	@Override
	public List<Transaction> getTransactionHistory(long accountNumber) throws InvalidAccountException {
		
		List<Transaction> transactions = new ArrayList<>();
		
		String sql = """
				Select * from transactions
				where account_number = ?
				""";
		
		try(
				Connection conn = db.getConnection();
				PreparedStatement ps = conn.prepareStatement(sql);
				){
			
			ps.setLong(1, accountNumber);
			
			try(ResultSet rs = ps.executeQuery();){
				
				
				
				while(rs.next()) {
					int transactionId = rs.getInt("transaction_id");
					Long accNum = rs.getLong("account_number");
					String transactionType = rs.getString("transaction_type");
					BigDecimal amount = rs.getBigDecimal("amount");
					String transactionRef = rs.getString("transaction_reference");
					LocalDateTime timestamp = rs.getObject("transaction_date", LocalDateTime.class);
					
					
					Transaction transaction = new Transaction(accNum, transactionType, amount, transactionRef, timestamp);
					transaction.setTransactionId(transactionId);
					
					transactions.add(transaction);	
					
				} 
				
			} 
			
			return transactions;
			
		} catch (SQLException e) {
			throw new IllegalStateException("Unable to retrive transaction history from database", e);
		}		
	}
	
	public void transferFunds(
	        long senderAccountNumber,
	        long receiverAccountNumber,
	        BigDecimal amount
	) throws InvalidAccountException, InsufficientBalanceException {

	    // 1. Validate amount
	    validateAmount(amount);

	    // 2. Validate that accounts are different
	    if (senderAccountNumber == receiverAccountNumber) {
	        throw new IllegalArgumentException(
	                "Sender and receiver accounts must be different"
	        );
	    }

	    try (Connection conn = db.getConnection()) {

	        conn.setAutoCommit(false);

	        try {

	            // 3. Determine locking order
	            long firstAccount = Math.min(
	                    senderAccountNumber, receiverAccountNumber
	            );

	            long secondAccount = Math.max(
	                    senderAccountNumber, receiverAccountNumber
	            );

	            // 4. Retrieve, validate and lock both accounts
	            Account first = getAccountForUpdate(conn, firstAccount);
	            Account second = getAccountForUpdate(conn, secondAccount);

	            Account sender = senderAccountNumber == firstAccount
	                    ? first : second;

	            Account receiver = receiverAccountNumber == firstAccount
	                    ? first : second;

	            // 5. Check available balance
	            if (sender.getBalance().compareTo(amount) < 0) {
	                throw new InsufficientBalanceException(
	                        "Insufficient funds for transfer"
	                );
	            }

	            // 6. Calculate new balances
	            BigDecimal senderAmount =
	                    sender.getBalance().subtract(amount);

	            BigDecimal receiverAmount =
	                    receiver.getBalance().add(amount);

	            // 7. Update database balances
	            updateBalance(conn, senderAccountNumber, senderAmount);

	            updateBalance(conn, receiverAccountNumber, receiverAmount);

	            // 8. Generate shared transfer reference
	            String transferRef = UUID.randomUUID().toString();

	            // 9. Record both transactions
	            recordTransaction(
	                    conn, senderAccountNumber,
	                    "TRANSFER", amount, transferRef
	            );

	            recordTransaction(
	                    conn, receiverAccountNumber,
	                    "TRANSFER", amount, transferRef
	            );

	            // 10. Commit everything
	            conn.commit();

	        } catch (Exception e) {

	            try {
	                conn.rollback();
	            } catch (SQLException rollbackError) {
	                e.addSuppressed(rollbackError);
	            }

	            throw e;
	        }

	    } catch (SQLException e) {

	        throw new IllegalStateException(
	                "Unable to transfer funds", e
	        );
	    }
	}

	
	
	
	private void updateBalance(Connection conn, long accountNumber, BigDecimal newBalance) throws SQLException {

	    String sql = """
	            UPDATE accounts
	            SET balance = ?
	            WHERE account_number = ?
	            """;

	    try (PreparedStatement ps = conn.prepareStatement(sql)) {

	        ps.setBigDecimal(1, newBalance);
	        ps.setLong(2, accountNumber);

	        int rowsUpdated = ps.executeUpdate();

	        if (rowsUpdated != 1) {
	            throw new SQLException(
	                    "Unable to update balance for account "
	                    + accountNumber
	            );
	        }
	    }
	}


	public boolean customerExists(int customerId) {
		
		String sql = """
				Select customer_id from customers
				where customer_id = ?
				""";
		
		try(
				Connection conn = db.getConnection();
				PreparedStatement ps = conn.prepareStatement(sql);
				){
			
			ps.setInt(1, customerId);
			
			try(ResultSet rs = ps.executeQuery()){
				return rs.next();
			}
			
		}catch (SQLException e) {
			throw new IllegalStateException("Unable to verify customer", e);
		}
	}
	
	private boolean accountExists(Connection conn, long accountNumber)
	        throws SQLException {

	    String sql = """
	        SELECT account_number FROM accounts
	        WHERE account_number = ?
	        """;

	    try (PreparedStatement ps = conn.prepareStatement(sql)) {

	        ps.setLong(1, accountNumber);

	        try (ResultSet rs = ps.executeQuery()) {
	            return rs.next();
	        }
	    }
	}
	
	private void validateAmount(BigDecimal amount) {

	    if (amount == null ||
	        amount.compareTo(BigDecimal.ZERO) <= 0) {

	        throw new IllegalArgumentException(
	            "Amount must be greater than zero"
	        );
	    }

	    if (amount.stripTrailingZeros().scale() > 2) {

	        throw new IllegalArgumentException(
	            "Amount cannot exceed two decimal places"
	        );
	    }
	}
	
	private void recordTransaction(
	        Connection conn,
	        long accountNumber,
	        String transactionType,
	        BigDecimal amount,
	        String transactionRef) throws SQLException {

	    String sql = """
	        INSERT INTO transactions
	        (account_number, transaction_type,
	         amount, transaction_reference)
	        VALUES (?, ?, ?, ?)
	        """;

	    try (PreparedStatement ps = conn.prepareStatement(sql)) {

	        ps.setLong(1, accountNumber);
	        ps.setString(2, transactionType);
	        ps.setBigDecimal(3, amount);
	        ps.setString(4, transactionRef);

	        int rowsAffected = ps.executeUpdate();

	        if (rowsAffected != 1) {
	            throw new SQLException(
	                "Transaction could not be completed"
	            );
	        }
	    }
	}


	@Override
	public void deposit(long accountNumber, BigDecimal amount)
	        throws InvalidAccountException {

	    validateAmount(amount);

	    String sql = """
	        UPDATE accounts
	        SET balance = balance + ?
	        WHERE account_number = ?
	        """;

	    try (Connection conn = db.getConnection()) {

	        conn.setAutoCommit(false);

	        try {

	            // Update the account balance
	            try (PreparedStatement ps = conn.prepareStatement(sql)) {

	                ps.setBigDecimal(1, amount);
	                ps.setLong(2, accountNumber);

	                int rowsAffected = ps.executeUpdate();

	                if (rowsAffected != 1) {
	                    throw new InvalidAccountException(
	                        "Account does not exist"
	                    );
	                }
	            }

	            // Record the transaction
	            recordTransaction(conn, accountNumber, "DEPOSIT", amount, null);

	            // Save both changes
	            conn.commit();

	        } catch (SQLException | InvalidAccountException |
	                 RuntimeException e) {

	            try {
	                conn.rollback();
	            } catch (SQLException rollbackError) {
	                e.addSuppressed(rollbackError);
	            }

	            throw e;
	        }

	    } catch (SQLException e) {

	        throw new IllegalStateException("Unable to complete deposit", e);
	    }
	}


	@Override
	public void withdraw(long accountNumber, BigDecimal amount)
			throws InvalidAccountException, InsufficientBalanceException {
		
		validateAmount(amount);
		
		String sql = """
		        UPDATE accounts
		        SET balance = balance - ?
		        WHERE account_number = ?
				AND balance >= ?
		        """;
		
		
		try(Connection conn = db.getConnection()){
			
			conn.setAutoCommit(false);
			
			try(PreparedStatement ps = conn.prepareStatement(sql)){
				
				ps.setBigDecimal(1, amount);
				ps.setLong(2, accountNumber);
				ps.setBigDecimal(3, amount);
				
				int rowsAffected = ps.executeUpdate();
				
				if (rowsAffected == 0) {

				    if (!accountExists(conn, accountNumber)) {
				        throw new InvalidAccountException(
				            "Account does not exist"
				        );
				    }

				    throw new InsufficientBalanceException(
				        "Insufficient funds"
				    );
				}
				
				recordTransaction(conn, accountNumber, "WITHDRAWAL", amount, null);
				conn.commit();
				
				
				
			} catch (SQLException | InvalidAccountException |
	                 RuntimeException | InsufficientBalanceException e) {

	            try {
	                conn.rollback();
	            } catch (SQLException rollbackError) {
	                e.addSuppressed(rollbackError);
	            }

	            throw e;
	        }
			
		} catch (SQLException e) {
			throw new IllegalStateException("Unable to complete withdrawal ", e);
		}
		
	}


}
