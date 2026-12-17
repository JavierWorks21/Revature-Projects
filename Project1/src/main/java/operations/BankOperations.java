package operations;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;

import exception.InsufficientBalanceException;
import exception.InvalidAccountException;
import model.Account;
import model.Customer;
import model.Transaction;

public interface BankOperations {
	
	 Customer createCustomer(String name, String email, String phone);
	
	 Account createAccount(int customerId, String accountType) throws InvalidAccountException;

	 Customer getCustomerById(int customerId) throws InvalidAccountException;
	 
	 void deposit(long accountNumber, BigDecimal amount)
		        throws InvalidAccountException;
	 
	 void withdraw(long accountNumber, BigDecimal amount)
		        throws InvalidAccountException, InsufficientBalanceException;
	 
	 Account getAccountById(long accountNumber)
		        throws InvalidAccountException;
	 
	 public void transferFunds(
		        long senderAccountNumber,
		        long receiverAccountNumber,
		        BigDecimal amount
		) throws InvalidAccountException, InsufficientBalanceException;
	 
	 List<Transaction> getTransactionHistory(long accountNumber) throws InvalidAccountException;

	 BigDecimal getBalance(long senderAccountNum) throws InvalidAccountException;
	 
	 List<Account> getAccountsByCustomerId(int customerId) throws SQLException;
	 
}
