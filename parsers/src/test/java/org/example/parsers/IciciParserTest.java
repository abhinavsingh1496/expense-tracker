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

class IciciParserTest {

    private IciciParser parser;
    private static final EmailSource ICICI_SOURCE = new EmailSource(
            EmailSource.Provider.GMAIL, "me@gmail.com", "Test");

    @BeforeEach
    void setUp() {
        parser = new IciciParser();
    }

    // --- canParse ---

    @Test
    void canParse_returnsTrue_forIciciBank() {
        assertTrue(parser.canParse("alerts@icicibank.com"));
    }

    @Test
    void canParse_returnsFalse_forUnknownSender() {
        assertFalse(parser.canParse("alerts@hdfcbank.net"));
    }

    // --- savings account debit ---

    @Test
    void parse_debitFromSavingsAccount() {
        EmailMessage msg = EmailMessage.builder()
                .messageId("msg-101")
                .sender("alerts@icicibank.com")
                .subject("ICICI Bank Acct XX1234 debited for Rs 3,200.00 on 12-Apr-2026. Info: UPI/PhonePe/ref123")
                .body("")
                .receivedAt(Instant.parse("2026-04-12T09:00:00Z"))
                .emailSource(ICICI_SOURCE)
                .build();

        Optional<Transaction> result = parser.parse(msg);

        assertTrue(result.isPresent());
        Transaction tx = result.get();
        assertEquals(new BigDecimal("3200.00"), tx.getAmount());
        assertEquals(Transaction.Type.DEBIT, tx.getType());
        assertEquals(Transaction.AccountType.BANK, tx.getAccountType());
        assertEquals("msg-101", tx.getMessageId());
    }

    @Test
    void parse_creditToSavingsAccount() {
        EmailMessage msg = EmailMessage.builder()
                .messageId("msg-102")
                .sender("alerts@icicibank.com")
                .subject("ICICI Bank Acct XX1234 credited for Rs 50,000.00 on 12-Apr-2026. Info: NEFT/SALARY")
                .body("")
                .receivedAt(Instant.parse("2026-04-12T10:00:00Z"))
                .emailSource(ICICI_SOURCE)
                .build();

        Optional<Transaction> result = parser.parse(msg);

        assertTrue(result.isPresent());
        Transaction tx = result.get();
        assertEquals(new BigDecimal("50000.00"), tx.getAmount());
        assertEquals(Transaction.Type.CREDIT, tx.getType());
        assertEquals(Transaction.AccountType.BANK, tx.getAccountType());
    }

    // --- credit card ---

    @Test
    void parse_creditCardDebit() {
        EmailMessage msg = EmailMessage.builder()
                .messageId("msg-103")
                .sender("alerts@icicibank.com")
                .subject("ICICI Bank Credit Card XX5678 used for Rs.1,499.00 at Netflix on 12-Apr-2026.")
                .body("")
                .receivedAt(Instant.parse("2026-04-12T11:00:00Z"))
                .emailSource(ICICI_SOURCE)
                .build();

        Optional<Transaction> result = parser.parse(msg);

        assertTrue(result.isPresent());
        Transaction tx = result.get();
        assertEquals(new BigDecimal("1499.00"), tx.getAmount());
        assertEquals(Transaction.Type.DEBIT, tx.getType());
        assertEquals(Transaction.AccountType.CREDIT_CARD, tx.getAccountType());
        assertEquals("Netflix", tx.getMerchant());
    }

    @Test
    void parse_creditCardDebitWithINRPrefix() {
        EmailMessage msg = EmailMessage.builder()
                .messageId("msg-104")
                .sender("alerts@icicibank.com")
                .subject("ICICI Bank Credit Card XX0001 used for INR 799.00 at Hotstar on 11-Apr-2026.")
                .body("")
                .receivedAt(Instant.parse("2026-04-11T20:00:00Z"))
                .emailSource(ICICI_SOURCE)
                .build();

        Optional<Transaction> result = parser.parse(msg);

        assertTrue(result.isPresent());
        Transaction tx = result.get();
        assertEquals(new BigDecimal("799.00"), tx.getAmount());
        assertEquals(Transaction.Type.DEBIT, tx.getType());
        assertEquals(Transaction.AccountType.CREDIT_CARD, tx.getAccountType());
        assertEquals("Hotstar", tx.getMerchant());
    }

    @Test
    void parse_returnsEmpty_forUnrecognisedSubject() {
        EmailMessage msg = EmailMessage.builder()
                .messageId("msg-105")
                .sender("alerts@icicibank.com")
                .subject("Your ICICI Bank statement for March 2026 is ready")
                .body("")
                .receivedAt(Instant.parse("2026-04-01T10:00:00Z"))
                .emailSource(ICICI_SOURCE)
                .build();

        Optional<Transaction> result = parser.parse(msg);

        assertTrue(result.isEmpty());
    }

    @Test
    void parse_amountWithoutCommas() {
        EmailMessage msg = EmailMessage.builder()
                .messageId("msg-106")
                .sender("alerts@icicibank.com")
                .subject("ICICI Bank Acct XX1234 debited for Rs 250.00 on 12-Apr-2026. Info: ATM/withdrawal")
                .body("")
                .receivedAt(Instant.parse("2026-04-12T08:00:00Z"))
                .emailSource(ICICI_SOURCE)
                .build();

        Optional<Transaction> result = parser.parse(msg);

        assertTrue(result.isPresent());
        assertEquals(new BigDecimal("250.00"), result.get().getAmount());
        assertEquals(Transaction.Type.DEBIT, result.get().getType());
    }
}
