package model;


public class Customer {
	
	private int id;
	private String name;
	private String email;
	private String phone;
	
	
	public Customer() {
	}
	
	public int getId() {
		return this.id;
	}
	
	public void setId(int id) {
		this.id = id;
	}

	public Customer(String name, String email, String phone) {
		
		//field checks
		if(name == null || name.isBlank()) {
			throw new IllegalArgumentException("Name cannot be empty");
		}
		
		if(email == null || email.isBlank()) {
			throw new IllegalArgumentException("email cannot be empty");
		}
		
		if(phone == null || phone.isBlank()) {
			throw new IllegalArgumentException("phone cannot be empty");
		}
		
		if (email == null || email.isBlank()) {
		    throw new IllegalArgumentException("Email cannot be empty");
		}

		//email checks
		if (!email.contains("@") || !email.contains(".")) {
		    throw new IllegalArgumentException("Invalid email format");
		}
		
		int atIndex = email.indexOf('@');
		int dotIndex = email.lastIndexOf('.');

		if (atIndex <= 0 ||
		    dotIndex <= atIndex + 1 ||
		    dotIndex == email.length() - 1) {

		    throw new IllegalArgumentException("Invalid email format");
		}
		
		//make phone check
		
		
		this.name = name;
		this.email = email;
		this.phone = phone;
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public String getEmail() {
		return email;
	}

	public void setEmail(String email) {
		this.email = email;
	}

	public String getPhone() {
		return phone;
	}

	public void setPhone(String phone) {
		this.phone = phone;
	}

	@Override
	public String toString() {
		
		String customerInfo = "Customer Info: \n" + "Id: " + this.id + "\n" + "Name: " + this.name + "\n" + 
		"Email: " + this.email + "\n" + "Phone Number: " + this.phone; 
		
		return customerInfo;
	}
	
	
	
}
