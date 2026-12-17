package model;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class AccountTest {

    private Account account;

    @BeforeEach
    void setUp() {
        account = new Account(1, "Savings");
    }

    @Test
    void shouldInitializeBalanceToZero() {
        assertEquals(BigDecimal.ZERO, account.getBalance());
    }

    @Test
    void shouldInitializeCustomerId() {
        assertEquals(1, account.getCustomerId());
    }

    @Test
    void shouldInitializeAccountType() {
        assertEquals("Savings", account.getAccountType());
    }

    @Test
    void shouldAssignAccountId() {
        account.setAccountId(1000L);

        assertEquals(1000L, account.getAccountId());
    }

    @Test
    void shouldUpdateCustomerId() {
        account.setCustomerId(2);

        assertEquals(2, account.getCustomerId());
    }

    @Test
    void shouldUpdateBalance() {
        BigDecimal amount = new BigDecimal("1500.00");

        account.setBalance(amount);

        assertEquals(amount, account.getBalance());
    }

    @Test
    void shouldUpdateAccountType() {
        account.setAccountType("Checkings");

        assertEquals("Checkings", account.getAccountType());
    }

    @Test
    void shouldMaintainDecimalPrecision() {
        BigDecimal amount = new BigDecimal("1500.99");

        account.setBalance(amount);

        assertEquals(amount, account.getBalance());
    }
}