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

class SbiParserTest {

    private static final EmailSource SBI_SOURCE = new EmailSource(
            EmailSource.Provider.GMAIL, "me@gmail.com", "Test");
    private SbiParser parser;

    @BeforeEach
    void setUp() {
        parser = new SbiParser();
    }

    // --- canParse ---

    @Test
    void canParse_returnsTrue_forSbiAlerts() {
        assertTrue(parser.canParse("sbialerts@sbi.co.in"));
    }

    @Test
    void canParse_returnsFalse_forUnknownSender() {
        assertFalse(parser.canParse("alerts@hdfcbank.net"));
    }

    // --- account debit ---

    @Test
    void parse_debitFromAccount() {
        // SBI format: "Your A/c XXXXXXXX1234 is debited by Rs.1,500.00 on 12-Apr-2026..."
        EmailMessage msg = EmailMessage.builder()
                .messageId("sbi-001")
                .sender("sbialerts@sbi.co.in")
                .subject("Your A/c XXXXXXXX1234 is debited by Rs.1,500.00 on 12-Apr-2026 (Ref No 123456789).")
                .body("")
                .receivedAt(Instant.parse("2026-04-12T10:00:00Z"))
                .emailSource(SBI_SOURCE)
                .build();

        Optional<Transaction> result = parser.parse(msg);

        assertTrue(result.isPresent());
        Transaction tx = result.get();
        assertEquals(new BigDecimal("1500.00"), tx.getAmount());
        assertEquals(Transaction.Type.DEBIT, tx.getType());
        assertEquals(Transaction.AccountType.BANK, tx.getAccountType());
        assertEquals("sbi-001", tx.getMessageId());
    }

    @Test
    void parse_creditToAccount() {
        // SBI format: "Your A/c XXXXXXXX1234 is credited by Rs.25,000.00 on 12-Apr-2026..."
        EmailMessage msg = EmailMessage.builder()
                .messageId("sbi-002")
                .sender("sbialerts@sbi.co.in")
                .subject("Your A/c XXXXXXXX1234 is credited by Rs.25,000.00 on 12-Apr-2026 (Ref No 987654321).")
                .body("")
                .receivedAt(Instant.parse("2026-04-12T11:00:00Z"))
                .emailSource(SBI_SOURCE)
                .build();

        Optional<Transaction> result = parser.parse(msg);

        assertTrue(result.isPresent());
        Transaction tx = result.get();
        assertEquals(new BigDecimal("25000.00"), tx.getAmount());
        assertEquals(Transaction.Type.CREDIT, tx.getType());
        assertEquals(Transaction.AccountType.BANK, tx.getAccountType());
    }

    @Test
    void parse_debitWithoutCommas() {
        EmailMessage msg = EmailMessage.builder()
                .messageId("sbi-003")
                .sender("sbialerts@sbi.co.in")
                .subject("Your A/c XXXXXXXX5678 is debited by Rs.500.00 on 12-Apr-2026 (Ref No 111222333).")
                .body("")
                .receivedAt(Instant.parse("2026-04-12T09:00:00Z"))
                .emailSource(SBI_SOURCE)
                .build();

        Optional<Transaction> result = parser.parse(msg);

        assertTrue(result.isPresent());
        assertEquals(new BigDecimal("500.00"), result.get().getAmount());
        assertEquals(Transaction.Type.DEBIT, result.get().getType());
    }

    @Test
    void parse_returnsEmpty_forUnrecognisedSubject() {
        EmailMessage msg = EmailMessage.builder()
                .messageId("sbi-004")
                .sender("sbialerts@sbi.co.in")
                .subject("Your SBI account statement for March 2026")
                .body("")
                .receivedAt(Instant.parse("2026-04-01T10:00:00Z"))
                .emailSource(SBI_SOURCE)
                .build();

        assertTrue(parser.parse(msg).isEmpty());
    }
}
