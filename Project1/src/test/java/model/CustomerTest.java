package model;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
class CustomerTest {

    private Customer customer;

    @BeforeEach
    void setUp() {
        customer = new Customer(
                "Javier",
                "javier@example.com",
                "1234567890"
        );
    }

    @Test
    void shouldCreateValidCustomer() {

        assertEquals("Javier", customer.getName());
        assertEquals("javier@example.com", customer.getEmail());
        assertEquals("1234567890", customer.getPhone());
    }

    @Test
    void shouldAssignCustomerId() {

        customer.setId(1);

        assertEquals(1, customer.getId());
    }
    
    
    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "   "})
    void shouldRejectInvalidNames(String name) {

        assertThrows(IllegalArgumentException.class, () -> {
            new Customer(
                    name,
                    "javier@example.com",
                    "1234567890"
            );
        });
    }
   
    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {
            " ",
            "invalidemail",
            "javier@",
            "@example.com",
            "javier@example.",
            "javier@.com",
            "javier@example"
    })
    void shouldRejectInvalidEmails(String email) {

        assertThrows(IllegalArgumentException.class, () -> {
            new Customer("Javier", email, "1234567890");
        });
    }

    @Test
    void shouldRejectNullPhoneNumber() {

        assertThrows(IllegalArgumentException.class, () -> {
            new Customer("Javier", "javier@example.com", null);
        });
    }

    @Test
    void shouldRejectEmptyPhoneNumber() {

        assertThrows(IllegalArgumentException.class, () -> {
            new Customer("Javier", "javier@example.com", "");
        });
    }

    @Test
    void shouldUpdateCustomerInformation() {

        customer.setName("John");
        customer.setEmail("john@example.com");
        customer.setPhone("9876543210");

        assertEquals("John", customer.getName());
        assertEquals("john@example.com", customer.getEmail());
        assertEquals("9876543210", customer.getPhone());
    }

    @Test
    void shouldReturnFormattedCustomerInformation() {

        customer.setId(1);

        String result = customer.toString();

        assertTrue(result.contains("Javier"));
        assertTrue(result.contains("javier@example.com"));
        assertTrue(result.contains("1234567890"));
        assertTrue(result.contains("Id: 1"));
    }
}