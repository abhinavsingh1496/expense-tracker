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

class PhonePeParserTest {

    private PhonePeParser parser;
    private static final EmailSource PHONEPE_SOURCE = new EmailSource(
            EmailSource.Provider.GMAIL, "me@gmail.com", "Test");

    @BeforeEach
    void setUp() {
        parser = new PhonePeParser();
    }

    // --- canParse ---

    @Test
    void canParse_returnsTrue_forPhonePeSender() {
        assertTrue(parser.canParse("noreply@phonepe.com"));
    }

    @Test
    void canParse_returnsFalse_forUnknownSender() {
        assertFalse(parser.canParse("noreply@paytm.com"));
    }

    // --- payment sent (debit) ---

    @Test
    void parse_paymentSent() {
        // PhonePe format: "Rs.500.00 sent to Merchant via PhonePe on 12-Apr-2026. Txn ID: TXN123."
        EmailMessage msg = EmailMessage.builder()
                .messageId("phonepe-001")
                .sender("noreply@phonepe.com")
                .subject("Rs.500.00 sent to Merchant via PhonePe on 12-Apr-2026. Txn ID: TXN123.")
                .body("")
                .receivedAt(Instant.parse("2026-04-12T10:00:00Z"))
                .emailSource(PHONEPE_SOURCE)
                .build();

        Optional<Transaction> result = parser.parse(msg);

        assertTrue(result.isPresent());
        Transaction tx = result.get();
        assertEquals(new BigDecimal("500.00"), tx.getAmount());
        assertEquals(Transaction.Type.DEBIT, tx.getType());
        assertEquals(Transaction.AccountType.WALLET, tx.getAccountType());
        assertEquals("phonepe-001", tx.getMessageId());
    }

    @Test
    void parse_paymentReceived() {
        // PhonePe format: "Rs.1,000.00 received from John via PhonePe on 12-Apr-2026. Txn ID: TXN456."
        EmailMessage msg = EmailMessage.builder()
                .messageId("phonepe-002")
                .sender("noreply@phonepe.com")
                .subject("Rs.1,000.00 received from John via PhonePe on 12-Apr-2026. Txn ID: TXN456.")
                .body("")
                .receivedAt(Instant.parse("2026-04-12T11:00:00Z"))
                .emailSource(PHONEPE_SOURCE)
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
                .messageId("phonepe-003")
                .sender("noreply@phonepe.com")
                .subject("Rs.10,500.00 sent to Shop via PhonePe on 12-Apr-2026. Txn ID: TXN789.")
                .body("")
                .receivedAt(Instant.parse("2026-04-12T09:00:00Z"))
                .emailSource(PHONEPE_SOURCE)
                .build();

        Optional<Transaction> result = parser.parse(msg);

        assertTrue(result.isPresent());
        assertEquals(new BigDecimal("10500.00"), result.get().getAmount());
        assertEquals(Transaction.Type.DEBIT, result.get().getType());
    }

    @Test
    void parse_returnsEmpty_forUnrecognisedSubject() {
        EmailMessage msg = EmailMessage.builder()
                .messageId("phonepe-004")
                .sender("noreply@phonepe.com")
                .subject("Your PhonePe account is now verified.")
                .body("")
                .receivedAt(Instant.parse("2026-04-01T10:00:00Z"))
                .emailSource(PHONEPE_SOURCE)
                .build();

        assertTrue(parser.parse(msg).isEmpty());
    }
}
