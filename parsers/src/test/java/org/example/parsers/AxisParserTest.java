package org.example.parsers;

import org.example.core.domain.EmailMessage;
import org.example.core.domain.EmailSource;
import org.example.core.domain.Transaction;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class AxisParserTest {

    private static final EmailSource AXIS_SOURCE = new EmailSource(
            EmailSource.Provider.GMAIL, "me@gmail.com", "Test");
    private AxisParser parser;

    @BeforeEach
    void setUp() {
        parser = new AxisParser();
    }

    // --- canParse ---

    @Test
    void canParse_returnsTrue_forAxisBank() {
        assertTrue(parser.canParse("alerts@axisbank.com"));
    }

    @Test
    void canParse_returnsFalse_forUnknownSender() {
        assertFalse(parser.canParse("alerts@kotak.com"));
    }

    // --- savings account ---

    @Test
    void parse_debitFromSavingsAccount() {
        // Axis format: "Rs.2,000.00 debited fr A/c XX1234 on 12-Apr-26.Info:UPI/ref/merchant"
        EmailMessage msg = EmailMessage.builder()
                .messageId("axis-001")
                .sender("alerts@axisbank.com")
                .subject("Rs.2,000.00 debited fr A/c XX1234 on 12-Apr-26.Info:UPI/ref/Zomato")
                .body("")
                .receivedAt(Instant.parse("2026-04-12T10:00:00Z"))
                .emailSource(AXIS_SOURCE)
                .build();

        Optional<Transaction> result = parser.parse(msg);

        assertTrue(result.isPresent());
        Transaction tx = result.get();
        assertEquals(new BigDecimal("2000.00"), tx.getAmount());
        assertEquals(Transaction.Type.DEBIT, tx.getType());
        assertEquals(Transaction.AccountType.BANK, tx.getAccountType());
        assertEquals("axis-001", tx.getMessageId());
    }

    @Test
    void parse_creditToSavingsAccount() {
        // Axis format: "Rs.10,000.00 credited to A/c XX1234 on 12-Apr-26.Info:NEFT/ref"
        EmailMessage msg = EmailMessage.builder()
                .messageId("axis-002")
                .sender("alerts@axisbank.com")
                .subject("Rs.10,000.00 credited to A/c XX1234 on 12-Apr-26.Info:NEFT/ref/salary")
                .body("")
                .receivedAt(Instant.parse("2026-04-12T11:00:00Z"))
                .emailSource(AXIS_SOURCE)
                .build();

        Optional<Transaction> result = parser.parse(msg);

        assertTrue(result.isPresent());
        Transaction tx = result.get();
        assertEquals(new BigDecimal("10000.00"), tx.getAmount());
        assertEquals(Transaction.Type.CREDIT, tx.getType());
        assertEquals(Transaction.AccountType.BANK, tx.getAccountType());
    }

    // --- credit card ---

    @Test
    void parse_creditCardDebit() {
        // Axis format: "Axis Bank: INR 599.00 spent on Credit Card XX5678 at Amazon on 12-Apr-2026"
        EmailMessage msg = EmailMessage.builder()
                .messageId("axis-003")
                .sender("alerts@axisbank.com")
                .subject("Axis Bank: INR 599.00 spent on Credit Card XX5678 at Amazon on 12-Apr-2026.")
                .body("")
                .receivedAt(Instant.parse("2026-04-12T12:00:00Z"))
                .emailSource(AXIS_SOURCE)
                .build();

        Optional<Transaction> result = parser.parse(msg);

        assertTrue(result.isPresent());
        Transaction tx = result.get();
        assertEquals(new BigDecimal("599.00"), tx.getAmount());
        assertEquals(Transaction.Type.DEBIT, tx.getType());
        assertEquals(Transaction.AccountType.CREDIT_CARD, tx.getAccountType());
        assertEquals("Amazon", tx.getMerchant());
    }

    @Test
    void parse_creditCardDebitWithCommas() {
        EmailMessage msg = EmailMessage.builder()
                .messageId("axis-004")
                .sender("alerts@axisbank.com")
                .subject("Axis Bank: INR 1,299.00 spent on Credit Card XX9999 at Flipkart on 11-Apr-2026.")
                .body("")
                .receivedAt(Instant.parse("2026-04-11T15:00:00Z"))
                .emailSource(AXIS_SOURCE)
                .build();

        Optional<Transaction> result = parser.parse(msg);

        assertTrue(result.isPresent());
        assertEquals(new BigDecimal("1299.00"), result.get().getAmount());
        assertEquals("Flipkart", result.get().getMerchant());
    }

    @Test
    void parse_returnsEmpty_forUnrecognisedSubject() {
        EmailMessage msg = EmailMessage.builder()
                .messageId("axis-005")
                .sender("alerts@axisbank.com")
                .subject("Your Axis Bank e-statement is ready")
                .body("")
                .receivedAt(Instant.parse("2026-04-01T10:00:00Z"))
                .emailSource(AXIS_SOURCE)
                .build();

        assertTrue(parser.parse(msg).isEmpty());
    }

    @Test
    void parse_amountWithoutCommas() {
        EmailMessage msg = EmailMessage.builder()
                .messageId("axis-006")
                .sender("alerts@axisbank.com")
                .subject("Rs.350.00 debited fr A/c XX1234 on 12-Apr-26.Info:POS/ref/BigBazaar")
                .body("")
                .receivedAt(Instant.parse("2026-04-12T09:00:00Z"))
                .emailSource(AXIS_SOURCE)
                .build();

        Optional<Transaction> result = parser.parse(msg);

        assertTrue(result.isPresent());
        assertEquals(new BigDecimal("350.00"), result.get().getAmount());
        assertEquals(Transaction.Type.DEBIT, result.get().getType());
    }
}
