package utility;
import java.util.Scanner;
import java.math.BigDecimal;

public class Input {
	
	private final Scanner scanner;
	
	public Input(Scanner scanner) {
		this.scanner = scanner;
	}
	
	
	public int readInt(String message) {

        while (true) {
            System.out.print(message);

            try {
                return Integer.parseInt(
                    scanner.nextLine().trim()
                );
            } catch (NumberFormatException e) {
                System.out.println(
                    "Invalid input. Please enter an integer."
                );
            }
        }
    }
	
	public long readLong(String message) {
		while (true) {
            System.out.print(message);

            try {
                return Long.parseLong(
                    scanner.nextLine().trim()
                );
            } catch (NumberFormatException e) {
                System.out.println(
                    "Invalid input. Please enter an integer."
                );
            }
        }
	}
	
	public BigDecimal readBigDecimal(String message) {
		while (true) {
            System.out.print(message);

            try {
                return new BigDecimal(scanner.nextLine().trim());
            } catch (NumberFormatException e) {
            	System.out.println(
            		    "Invalid input. Please enter a valid decimal number."
            		);
            }
        }
		
	}

    public String readString(String message) {

        while (true) {
            System.out.print(message);

            String input = scanner.nextLine().trim();

            if (!input.isEmpty()) {
                return input;
            }

            System.out.println("Input cannot be empty.");
        }
    }

    public int readMenuChoice(String message, int min, int max) {

        while (true) {
            int choice = readInt(message);

            if (choice >= min && choice <= max) {
                return choice;
            }

            System.out.println(
                "Please enter a number between "
                + min + " and " + max + "."
            );
        }
    }
	

}
