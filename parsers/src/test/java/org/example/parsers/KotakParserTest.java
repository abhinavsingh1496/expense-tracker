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

class KotakParserTest {

    private static final EmailSource KOTAK_SOURCE = new EmailSource(
            EmailSource.Provider.GMAIL, "me@gmail.com", "Test");
    private KotakParser parser;

    @BeforeEach
    void setUp() {
        parser = new KotakParser();
    }

    // --- canParse ---

    @Test
    void canParse_returnsTrue_forKotakAlerts() {
        assertTrue(parser.canParse("alerts@kotak.com"));
    }

    @Test
    void canParse_returnsFalse_forUnknownSender() {
        assertFalse(parser.canParse("alerts@axisbank.com"));
    }

    // --- debit ---

    @Test
    void parse_debitFromAccount() {
        // Kotak format: "INR 1,500.00 debited from A/c XX1234 on 12-Apr-2026. Info: UPI/AMAZON."
        EmailMessage msg = EmailMessage.builder()
                .messageId("kotak-001")
                .sender("alerts@kotak.com")
                .subject("INR 1,500.00 debited from A/c XX1234 on 12-Apr-2026. Info: UPI/AMAZON.")
                .body("")
                .receivedAt(Instant.parse("2026-04-12T10:00:00Z"))
                .emailSource(KOTAK_SOURCE)
                .build();

        Optional<Transaction> result = parser.parse(msg);

        assertTrue(result.isPresent());
        Transaction tx = result.get();
        assertEquals(new BigDecimal("1500.00"), tx.getAmount());
        assertEquals(Transaction.Type.DEBIT, tx.getType());
        assertEquals(Transaction.AccountType.BANK, tx.getAccountType());
        assertEquals("kotak-001", tx.getMessageId());
    }

    @Test
    void parse_creditToAccount() {
        // Kotak format: "INR 25,000.00 credited to A/c XX1234 on 12-Apr-2026. Info: NEFT."
        EmailMessage msg = EmailMessage.builder()
                .messageId("kotak-002")
                .sender("alerts@kotak.com")
                .subject("INR 25,000.00 credited to A/c XX1234 on 12-Apr-2026. Info: NEFT.")
                .body("")
                .receivedAt(Instant.parse("2026-04-12T11:00:00Z"))
                .emailSource(KOTAK_SOURCE)
                .build();

        Optional<Transaction> result = parser.parse(msg);

        assertTrue(result.isPresent());
        Transaction tx = result.get();
        assertEquals(new BigDecimal("25000.00"), tx.getAmount());
        assertEquals(Transaction.Type.CREDIT, tx.getType());
        assertEquals(Transaction.AccountType.BANK, tx.getAccountType());
    }

    @Test
    void parse_amountWithoutCommas() {
        EmailMessage msg = EmailMessage.builder()
                .messageId("kotak-003")
                .sender("alerts@kotak.com")
                .subject("INR 500.00 debited from A/c XX5678 on 12-Apr-2026. Info: POS.")
                .body("")
                .receivedAt(Instant.parse("2026-04-12T09:00:00Z"))
                .emailSource(KOTAK_SOURCE)
                .build();

        Optional<Transaction> result = parser.parse(msg);

        assertTrue(result.isPresent());
        assertEquals(new BigDecimal("500.00"), result.get().getAmount());
        assertEquals(Transaction.Type.DEBIT, result.get().getType());
    }

    @Test
    void parse_returnsEmpty_forUnrecognisedSubject() {
        EmailMessage msg = EmailMessage.builder()
                .messageId("kotak-004")
                .sender("alerts@kotak.com")
                .subject("Your Kotak account statement is ready for download.")
                .body("")
                .receivedAt(Instant.parse("2026-04-01T10:00:00Z"))
                .emailSource(KOTAK_SOURCE)
                .build();

        assertTrue(parser.parse(msg).isEmpty());
    }
}
