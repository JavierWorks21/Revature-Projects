package model;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class CurrentAccountTest {

    private CurrentAccount account;

    @BeforeEach
    void setUp() {
        account = new CurrentAccount(1);
    }

    @Test
    void shouldCreateCurrentAccount() {
        assertEquals("Checkings", account.getAccountType());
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
        Account current = new CurrentAccount(2);

        assertEquals("Checkings", current.getAccountType());
        assertEquals(2, current.getCustomerId());
    }
}