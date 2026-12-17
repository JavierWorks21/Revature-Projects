import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;
import java.util.Scanner;

import exception.InsufficientBalanceException;
import exception.InvalidAccountException;
import model.Account;
import model.Customer;
import model.Transaction;
import operations.BankOperations;
import operations.BankingOperations;
import utility.Input;

public class Main {

	public static void main(String[] args) {
		
		Scanner scanner = new Scanner(System.in);
		
		Input input = new Input(scanner);
		BankOperations bank = new BankingOperations();
		int option;
		
		do {
			System.out.println("====================================");
			System.out.println("BANKING MANAGEMENT SYSTEM");
			System.out.println("====================================");
			System.out.println("1. Create Customer");
			System.out.println("2. Create Bank Account");
			System.out.println("3. View Customer Details");
			System.out.println("4. Deposit Money");
			System.out.println("5. Withdraw Money");
			System.out.println("6. Check Account Balance");
			System.out.println("7. Transfer Money");
			System.out.println("8. View Transaction History");
			System.out.println("9. Exit");
			
			System.out.println();
//			System.out.println("Enter your choice: ");
			
			option = input.readMenuChoice("Enter your choice: ", 1, 9);
			
			
//			option  = input.nextInt();
//			input.nextLine();
			
			switch (option) {
			case 1: {

//			    System.out.println("Enter customer name: ");
//			    String name = input.nextLine();
			    String name = input.readString("Enter customer name: ");
			    
			    
//			    System.out.println("Enter customer email: ");
//			    String email = input.nextLine();
			    String email = input.readString("Enter customer email: ");

			    

//			    System.out.println("Enter customer phone number: ");
//			    String phoneNumber = input.nextLine();
			    
			    String phoneNumber = input.readString("Enter phone number: ");

			    try {

			        Customer customer = bank.createCustomer(
			            name, email, phoneNumber
			        );
			        
			        System.out.println();
			        System.out.println("Customer created successfully!");
			        System.out.println("Customer ID: " + customer.getId());
			        System.out.println();

			    } catch (IllegalArgumentException e) {

			        System.out.println(e.getMessage());

			    } catch (IllegalStateException e) {
			    	System.out.println(e.getMessage());
				}

			    break;
			} case 2: {
				
				System.out.println("Choose Account Type:");
				System.out.println("1. Checkings");
				System.out.println("2. Savings");
				
				int choice = input.readMenuChoice("Enter your choice: ", 1, 2);
				
				String accountType = choice == 1 ? "Checkings" : "Savings";
				
				int customerId = input.readInt("Enter customer ID: ");
				
				try {
					
					Account account = bank.createAccount(customerId, accountType);
					System.out.println("Account created Succesfully");
					System.out.println("Customer: " + customerId + "\nCreated a " + accountType + " account");
					System.out.println("Account number: " + account.getAccountId());
					
				} catch (InvalidAccountException | 
						IllegalStateException e) {
					System.out.println(e.getMessage());
				}
	
				break;
			} case 3: {

			    int customerId = input.readInt("Enter Customer ID: ");

			    try {

			        Customer customer = bank.getCustomerById(customerId);

			        List<Account> accounts =
			                bank.getAccountsByCustomerId(customerId);

			        System.out.println();
			        System.out.println("============================");
			        System.out.println("      CUSTOMER DETAILS");
			        System.out.println("============================");

			        System.out.println("ID: " + customer.getId());
			        System.out.println("Name: " + customer.getName());
			        System.out.println("Email: " + customer.getEmail());
			        System.out.println("Phone: " + customer.getPhone());

			        System.out.println("============================");
			        System.out.println("       BANK ACCOUNTS");
			        System.out.println("============================");

			        System.out.println("Total accounts: " + accounts.size());

			        if (accounts.isEmpty()) {

			            System.out.println("Customer has no bank accounts.");

			        } else {

			            for (Account account : accounts) {

			                System.out.println("----------------------------");

			                System.out.println("Account Number: "
			                        + account.getAccountId());

			                System.out.println("Account Type: "
			                        + account.getAccountType());

			                System.out.printf("Balance: $%,.2f%n",
			                        account.getBalance());
			            }
			        }

			        System.out.println("============================");
			        System.out.println();

			    } catch (InvalidAccountException | IllegalStateException | SQLException e) {

			        System.out.println(e.getMessage());
			    }

			    break;
			} case 4: {
				
				System.out.println();
				System.out.println("Depositing Money");
				
				long accountNumber = input.readLong("Enter your account number: ");
				BigDecimal amount = input.readBigDecimal("Enter Amount depositing: ");
				
				try {
					
					bank.deposit(accountNumber, amount);
					System.out.println("Deposit Successful");
					System.out.println("Amount deposited: $" + amount);
					
					Account account = bank.getAccountById(accountNumber);
					System.out.println("Remaining Balance: $" + account.getBalance());
					
					
				} catch (IllegalStateException | 
						IllegalArgumentException|
						InvalidAccountException e) {
					
					System.out.println(e.getMessage());
					
				}
				
				break;
			} case 5: {
				
				System.out.println();
				System.out.println("Withdrawing Money");
				
				long accountNumber = input.readLong("Enter account number: ");
				BigDecimal amount = input.readBigDecimal("Enter amount to withdraw: ");
				
				try {
					
					bank.withdraw(accountNumber, amount);
					System.out.println("Withdrawl Successful");
					System.out.println("Amount withdrew: $" + amount);
					
					Account account = bank.getAccountById(accountNumber);
					System.out.println("Remaining Balance: $" + account.getBalance());
					
				} catch (IllegalArgumentException | 
						IllegalStateException | 
						InsufficientBalanceException | InvalidAccountException e) {
					
					System.out.println(e.getMessage());
					
				}
				
				break;
			}
			case 6:{
				long accountNumber = input.readLong("Enter account number: ");
				
				try {
					
					Account accountDetails = bank.getAccountById(accountNumber);
					
					System.out.println();
			        System.out.println("============================");
			        System.out.println("      ACCOUNT DETAILS");
			        System.out.println("============================");
			        System.out.println("Account Number: " + accountDetails.getAccountId());
			        System.out.println("Customer Id connected to account: " + accountDetails.getCustomerId());
			        System.out.println("Account Type: " + accountDetails.getAccountType());
			        System.out.println("Account Total Balance: $" + accountDetails.getBalance());
			        System.out.println("============================");
			        System.out.println();
					
					
				} catch (InvalidAccountException | IllegalStateException e) {
					System.out.println(e.getMessage());
				}
				break;
			} case 7: {

			    System.out.println("\nTransferring Funds");
			    System.out.println("----------------------------------------");

			    long senderAccountNum = input.readLong(
			            "Enter your account number: ");

			    long receiverAccountNum = input.readLong(
			            "Enter the receiver's account number: ");

			    BigDecimal amountToSend = input.readBigDecimal(
			            "Enter the amount you want to transfer: ");

			    try {
			        bank.transferFunds(
			                senderAccountNum,
			                receiverAccountNum,
			                amountToSend
			        );

			    } catch (InvalidAccountException |
			             InsufficientBalanceException |
			             IllegalArgumentException e) {

			        System.out.println("Transfer failed: " + e.getMessage());
			        break;

			    } catch (IllegalStateException e) {

			        System.out.println("Unable to confirm transfer completion.");
			        break;
			    }

			    System.out.println("\nTransfer Successful!");
			    System.out.println("----------------------------------------");

			    System.out.printf("Amount transferred: $%,.2f%n",
			            amountToSend);

			    try {
			        System.out.printf("Sender's new balance: $%,.2f%n",
			                bank.getBalance(senderAccountNum));

			        System.out.printf("Receiver's new balance: $%,.2f%n",
			                bank.getBalance(receiverAccountNum));

			    } catch (InvalidAccountException | IllegalStateException e) {

			        System.out.println(
			                "Transfer completed, but unable to retrieve balances."
			        );
			    }

			    System.out.println("----------------------------------------");

			    break;
			} case 8: {
				
				System.out.println();
				System.out.println("Viewing Transaction History");
				long accountNumber = input.readLong("Enter account number: ");
				
				System.out.println();
				System.out.println("Transaction History for account: " + accountNumber);
				try {
					List<Transaction> transactions = bank.getTransactionHistory(accountNumber);
					
					if(transactions.isEmpty()) {
						System.out.println("There hasnt been a transaction made yet");
					}
					
					for(Transaction transaction : transactions) {
						System.out.println(transaction);
					}
					
				} catch (InvalidAccountException e) {
					System.out.println(e.getMessage());
				}
				
				break;
			}
			default:
				throw new IllegalArgumentException("Unexpected value: " + option);
			}
		
			
		} while(option != 9);
		
	}
	

}
