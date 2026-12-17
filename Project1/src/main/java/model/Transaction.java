package model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class Transaction {
	
	private int transactionId;
	private long accountNumber;
	private String transactionType;
	private BigDecimal amount;
	private String transactionRef;
	private LocalDateTime transactionDate;
	
	public Transaction(long accountNumber, 
					   String transactionType, 
					   BigDecimal amount,
					   String transactionRef,
					   LocalDateTime transactionDateTime) 
	{
		this.accountNumber = accountNumber;
		this.transactionType = transactionType;
		this.amount = amount;
		this.transactionRef = transactionRef;
		this.transactionDate = transactionDateTime;
		
	}

	public int getTransactionId() {
		return transactionId;
	}

	public void setTransactionId(int transactionId) {
		this.transactionId = transactionId;
	}

	public long getAccountNumber() {
		return accountNumber;
	}

	public void setAccountNumber(long accountNumber) {
		this.accountNumber = accountNumber;
	}

	public String getTransactionType() {
		return transactionType;
	}

	public void setTransactionType(String transactionType) {
		this.transactionType = transactionType;
	}

	public BigDecimal getAmount() {
		return amount;
	}

	public void setAmount(BigDecimal amount) {
		this.amount = amount;
	}

	public String getTransactionRef() {
		return transactionRef;
	}

	public void setTransactionRef(String transactionRef) {
		this.transactionRef = transactionRef;
	}

	public LocalDateTime getTransactionDate() {
		return transactionDate;
	}

	public void setTransactionDate(LocalDateTime transactionDate) {
		this.transactionDate = transactionDate;
	}

	@Override
	public String toString() {

	    DateTimeFormatter formatter =
	            DateTimeFormatter.ofPattern("MM/dd/yyyy hh:mm a");

	    return """
	            ----------------------------------------
	            Transaction ID:  %d
	            Account Number:  %d
	            Type:            %s
	            Amount:          $%,.2f
	            Reference:       %s
	            Date:            %s
	            ----------------------------------------
	            """.formatted(
	                transactionId,
	                accountNumber,
	                transactionType,
	                amount,
	                transactionRef,
	                transactionDate.format(formatter)
	            );
	}
	
	


}
