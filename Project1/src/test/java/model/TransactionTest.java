package model;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class TransactionTest {

    private Transaction transaction;
    private LocalDateTime date;
    private BigDecimal amount;

    @BeforeEach
    void setUp() {

        date = LocalDateTime.of(2026, 12, 16, 10, 30);
        amount = new BigDecimal("500.00");

        transaction = new Transaction(
                1000L,
                "DEPOSIT",
                amount,
                "REF-123",
                date
        );
    }

    @Test
    void shouldInitializeAccountNumber() {
        assertEquals(1000L, transaction.getAccountNumber());
    }

    @Test
    void shouldInitializeTransactionType() {
        assertEquals("DEPOSIT", transaction.getTransactionType());
    }

    @Test
    void shouldInitializeTransactionAmount() {
        assertEquals(amount, transaction.getAmount());
    }

    @Test
    void shouldInitializeTransactionReference() {
        assertEquals("REF-123", transaction.getTransactionRef());
    }

    @Test
    void shouldInitializeTransactionDate() {
        assertEquals(date, transaction.getTransactionDate());
    }

    @Test
    void shouldAssignTransactionId() {
        transaction.setTransactionId(1);

        assertEquals(1, transaction.getTransactionId());
    }

    @Test
    void shouldUpdateTransactionAmount() {
        BigDecimal newAmount = new BigDecimal("750.25");

        transaction.setAmount(newAmount);

        assertEquals(newAmount, transaction.getAmount());
    }

    @Test
    void shouldUpdateTransactionType() {
        transaction.setTransactionType("WITHDRAW");

        assertEquals("WITHDRAW", transaction.getTransactionType());
    }

    @Test
    void shouldUpdateAccountNumber() {
        transaction.setAccountNumber(1001L);

        assertEquals(1001L, transaction.getAccountNumber());
    }

    @Test
    void shouldUpdateTransactionReference() {
        transaction.setTransactionRef("REF-456");

        assertEquals("REF-456", transaction.getTransactionRef());
    }

    @Test
    void shouldUpdateTransactionDate() {
        LocalDateTime newDate = date.plusDays(1);

        transaction.setTransactionDate(newDate);

        assertEquals(newDate, transaction.getTransactionDate());
    }

    @Test
    void shouldFormatTransactionInformation() {

        transaction.setTransactionId(1);

        String result = transaction.toString();

        assertTrue(result.contains("1000"));
        assertTrue(result.contains("DEPOSIT"));
        assertTrue(result.contains("REF-123"));
        assertTrue(result.contains("12/16/2026"));
    }
}