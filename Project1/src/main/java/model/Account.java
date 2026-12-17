package model;
	
import java.math.BigDecimal;
	
	public class Account {
		
		private int customerId;
		private long accountId;
		private BigDecimal balance;
		private String accountType;
	
		
		
		public Account(int customerId, String accountType) {
			this.customerId = customerId;
			this.accountType = accountType;
			this.balance = BigDecimal.ZERO;
		}
		
	
		public int getCustomerId() {
			return customerId;
		}
	
	
		public void setCustomerId(int customerId) {
			this.customerId = customerId;
		}
	
	
		public long getAccountId() {
			return accountId;
		}		
		
		public void setAccountId(long accountNumber) {
			this.accountId = accountNumber;
		}
	
		public BigDecimal getBalance() {
			return balance;
		}
		
		public void setBalance(BigDecimal balance) {
		    this.balance = balance;
		}
	
		public String getAccountType() {
			return accountType;
		}
	
	
		public void setAccountType(String accountType) {
			this.accountType = accountType;
		}
		
		
		public void displayAccountNum() {
			System.out.println("Account Number: " + getAccountId());
		}
		
		
		
	}
