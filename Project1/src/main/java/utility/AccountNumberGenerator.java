package utility;

import java.util.Random;

public class AccountNumberGenerator {
	
	private static int accountNum = 1000;
	
	public static int createAccountNumber() {
		return accountNum++;
	}

}
