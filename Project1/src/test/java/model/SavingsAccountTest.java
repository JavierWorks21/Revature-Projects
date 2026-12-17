package model;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class SavingsAccountTest {

    private SavingsAccount account;

    @BeforeEach
    void setUp() {
        account = new SavingsAccount(1);
    }

    @Test
    void shouldCreateSavingsAccount() {
        assertEquals("Savings", account.getAccountType());
    }

    @Test
    void shouldInitializeCustomerId() {
        assertEquals(1, account.getCustomerId());
    }

    @Test
    void shouldInitializeBalanceToZero() {
        assertEquals(BigDecimal.ZERO, account.getBalance());
    }

    @Test
    void shouldInheritFromAccount() {
        assertInstanceOf(Account.class, account);
    }

    @Test
    void shouldSupportPolymorphism() {
        Account savings = new SavingsAccount(2);

        assertEquals("Savings", savings.getAccountType());
        assertEquals(2, savings.getCustomerId());
    }
}