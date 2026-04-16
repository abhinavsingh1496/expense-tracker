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

class PaytmParserTest {

    private PaytmParser parser;
    private static final EmailSource PAYTM_SOURCE = new EmailSource(
            EmailSource.Provider.GMAIL, "me@gmail.com", "Test");

    @BeforeEach
    void setUp() {
        parser = new PaytmParser();
    }

    // --- canParse ---

    @Test
    void canParse_returnsTrue_forPaytmSender() {
        assertTrue(parser.canParse("noreply@paytm.com"));
    }

    @Test
    void canParse_returnsFalse_forUnknownSender() {
        assertFalse(parser.canParse("noreply@phonepe.com"));
    }

    // --- wallet debit ---

    @Test
    void parse_walletDebit() {
        // Paytm format: "Rs.500.00 debited from Paytm Wallet on 12-Apr-2026. Txn ID: 123456."
        EmailMessage msg = EmailMessage.builder()
                .messageId("paytm-001")
                .sender("noreply@paytm.com")
                .subject("Rs.500.00 debited from Paytm Wallet on 12-Apr-2026. Txn ID: 123456.")
                .body("")
                .receivedAt(Instant.parse("2026-04-12T10:00:00Z"))
                .emailSource(PAYTM_SOURCE)
                .build();

        Optional<Transaction> result = parser.parse(msg);

        assertTrue(result.isPresent());
        Transaction tx = result.get();
        assertEquals(new BigDecimal("500.00"), tx.getAmount());
        assertEquals(Transaction.Type.DEBIT, tx.getType());
        assertEquals(Transaction.AccountType.WALLET, tx.getAccountType());
        assertEquals("paytm-001", tx.getMessageId());
    }

    @Test
    void parse_walletCredit() {
        // Paytm format: "Rs.1,000.00 credited to Paytm Wallet on 12-Apr-2026. Txn ID: 654321."
        EmailMessage msg = EmailMessage.builder()
                .messageId("paytm-002")
                .sender("noreply@paytm.com")
                .subject("Rs.1,000.00 credited to Paytm Wallet on 12-Apr-2026. Txn ID: 654321.")
                .body("")
                .receivedAt(Instant.parse("2026-04-12T11:00:00Z"))
                .emailSource(PAYTM_SOURCE)
                .build();

        Optional<Transaction> result = parser.parse(msg);

        assertTrue(result.isPresent());
        Transaction tx = result.get();
        assertEquals(new BigDecimal("1000.00"), tx.getAmount());
        assertEquals(Transaction.Type.CREDIT, tx.getType());
        assertEquals(Transaction.AccountType.WALLET, tx.getAccountType());
    }

    @Test
    void parse_amountWithCommas() {
        EmailMessage msg = EmailMessage.builder()
                .messageId("paytm-003")
                .sender("noreply@paytm.com")
                .subject("Rs.10,500.00 debited from Paytm Wallet on 12-Apr-2026. Txn ID: 999.")
                .body("")
                .receivedAt(Instant.parse("2026-04-12T09:00:00Z"))
                .emailSource(PAYTM_SOURCE)
                .build();

        Optional<Transaction> result = parser.parse(msg);

        assertTrue(result.isPresent());
        assertEquals(new BigDecimal("10500.00"), result.get().getAmount());
    }

    @Test
    void parse_returnsEmpty_forUnrecognisedSubject() {
        EmailMessage msg = EmailMessage.builder()
                .messageId("paytm-004")
                .sender("noreply@paytm.com")
                .subject("Your Paytm KYC is due for renewal.")
                .body("")
                .receivedAt(Instant.parse("2026-04-01T10:00:00Z"))
                .emailSource(PAYTM_SOURCE)
                .build();

        assertTrue(parser.parse(msg).isEmpty());
    }
}
