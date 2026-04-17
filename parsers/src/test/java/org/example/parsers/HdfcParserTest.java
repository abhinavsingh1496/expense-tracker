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

class HdfcParserTest {

    private static final EmailSource HDFC_SOURCE = new EmailSource(
            EmailSource.Provider.GMAIL, "me@gmail.com", "Test");
    private HdfcParser parser;

    @BeforeEach
    void setUp() {
        parser = new HdfcParser();
    }

    // --- canParse ---

    @Test
    void canParse_returnsTrue_forHdfcBankNet() {
        assertTrue(parser.canParse("alerts@hdfcbank.net"));
    }

    @Test
    void canParse_returnsTrue_forNoreplyHdfcBank() {
        assertTrue(parser.canParse("noreply@hdfcbank.com"));
    }

    @Test
    void canParse_returnsFalse_forUnknownSender() {
        assertFalse(parser.canParse("alerts@icicibank.com"));
    }

    // --- debit from savings account (subject-only pattern) ---

    @Test
    void parse_debitFromSavingsAccount() {
        EmailMessage msg = EmailMessage.builder()
                .messageId("msg-001")
                .sender("alerts@hdfcbank.net")
                .subject("HDFC Bank: INR 2,500.00 debited from A/c **1234 on 12-Apr-26. Info: UPI-Amazon Pay-9876543210@apl")
                .body("")
                .receivedAt(Instant.parse("2026-04-12T10:00:00Z"))
                .emailSource(HDFC_SOURCE)
                .build();

        Optional<Transaction> result = parser.parse(msg);

        assertTrue(result.isPresent());
        Transaction tx = result.get();
        assertEquals(new BigDecimal("2500.00"), tx.getAmount());
        assertEquals(Transaction.Type.DEBIT, tx.getType());
        assertEquals(Transaction.AccountType.BANK, tx.getAccountType());
        assertEquals("msg-001", tx.getMessageId());
    }

    @Test
    void parse_creditToSavingsAccount() {
        EmailMessage msg = EmailMessage.builder()
                .messageId("msg-002")
                .sender("alerts@hdfcbank.net")
                .subject("HDFC Bank: INR 15,000.00 credited to A/c **5678 on 12-Apr-26. Info: NEFT-SALARY-APRIL")
                .body("")
                .receivedAt(Instant.parse("2026-04-12T11:00:00Z"))
                .emailSource(HDFC_SOURCE)
                .build();

        Optional<Transaction> result = parser.parse(msg);

        assertTrue(result.isPresent());
        Transaction tx = result.get();
        assertEquals(new BigDecimal("15000.00"), tx.getAmount());
        assertEquals(Transaction.Type.CREDIT, tx.getType());
        assertEquals(Transaction.AccountType.BANK, tx.getAccountType());
    }

    // --- credit card debit ---

    @Test
    void parse_creditCardDebit() {
        EmailMessage msg = EmailMessage.builder()
                .messageId("msg-003")
                .sender("alerts@hdfcbank.net")
                .subject("Alert : HDFC Bank Credit Card XX4321 has been used for INR 899.00 at Swiggy on 2026-04-12.")
                .body("")
                .receivedAt(Instant.parse("2026-04-12T12:00:00Z"))
                .emailSource(HDFC_SOURCE)
                .build();

        Optional<Transaction> result = parser.parse(msg);

        assertTrue(result.isPresent());
        Transaction tx = result.get();
        assertEquals(new BigDecimal("899.00"), tx.getAmount());
        assertEquals(Transaction.Type.DEBIT, tx.getType());
        assertEquals(Transaction.AccountType.CREDIT_CARD, tx.getAccountType());
        assertEquals("Swiggy", tx.getMerchant());
    }

    @Test
    void parse_creditCardDebitWithRupeeSymbol() {
        EmailMessage msg = EmailMessage.builder()
                .messageId("msg-004")
                .sender("noreply@hdfcbank.com")
                .subject("Alert : HDFC Bank Credit Card XX9999 has been used for Rs. 1,199.00 at Zomato on 2026-04-11.")
                .body("")
                .receivedAt(Instant.parse("2026-04-11T18:00:00Z"))
                .emailSource(HDFC_SOURCE)
                .build();

        Optional<Transaction> result = parser.parse(msg);

        assertTrue(result.isPresent());
        Transaction tx = result.get();
        assertEquals(new BigDecimal("1199.00"), tx.getAmount());
        assertEquals(Transaction.Type.DEBIT, tx.getType());
        assertEquals(Transaction.AccountType.CREDIT_CARD, tx.getAccountType());
        assertEquals("Zomato", tx.getMerchant());
    }

    @Test
    void parse_returnsEmpty_forUnrecognisedSubject() {
        EmailMessage msg = EmailMessage.builder()
                .messageId("msg-005")
                .sender("alerts@hdfcbank.net")
                .subject("Your HDFC Bank statement is ready")
                .body("")
                .receivedAt(Instant.parse("2026-04-12T10:00:00Z"))
                .emailSource(HDFC_SOURCE)
                .build();

        Optional<Transaction> result = parser.parse(msg);

        assertTrue(result.isEmpty());
    }

    @Test
    void parse_amountWithoutCommas() {
        EmailMessage msg = EmailMessage.builder()
                .messageId("msg-006")
                .sender("alerts@hdfcbank.net")
                .subject("HDFC Bank: INR 500.00 debited from A/c **1234 on 12-Apr-26. Info: POS-BigBazaar")
                .body("")
                .receivedAt(Instant.parse("2026-04-12T10:00:00Z"))
                .emailSource(HDFC_SOURCE)
                .build();

        Optional<Transaction> result = parser.parse(msg);

        assertTrue(result.isPresent());
        assertEquals(new BigDecimal("500.00"), result.get().getAmount());
    }
}
