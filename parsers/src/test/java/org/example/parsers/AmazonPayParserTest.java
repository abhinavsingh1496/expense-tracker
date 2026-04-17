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

class AmazonPayParserTest {

    private static final EmailSource AMAZON_SOURCE = new EmailSource(
            EmailSource.Provider.GMAIL, "me@gmail.com", "Test");
    private AmazonPayParser parser;

    @BeforeEach
    void setUp() {
        parser = new AmazonPayParser();
    }

    // --- canParse ---

    @Test
    void canParse_returnsTrue_forAmazonSender() {
        assertTrue(parser.canParse("no-reply@amazon.in"));
    }

    @Test
    void canParse_returnsFalse_forUnknownSender() {
        assertFalse(parser.canParse("noreply@paytm.com"));
    }

    // --- payment sent (debit) ---

    @Test
    void parse_paymentSent() {
        // Amazon Pay format: "You have paid Rs.500.00 to Zomato using Amazon Pay on 12-Apr-2026."
        EmailMessage msg = EmailMessage.builder()
                .messageId("amazon-001")
                .sender("no-reply@amazon.in")
                .subject("You have paid Rs.500.00 to Zomato using Amazon Pay on 12-Apr-2026.")
                .body("")
                .receivedAt(Instant.parse("2026-04-12T10:00:00Z"))
                .emailSource(AMAZON_SOURCE)
                .build();

        Optional<Transaction> result = parser.parse(msg);

        assertTrue(result.isPresent());
        Transaction tx = result.get();
        assertEquals(new BigDecimal("500.00"), tx.getAmount());
        assertEquals(Transaction.Type.DEBIT, tx.getType());
        assertEquals(Transaction.AccountType.WALLET, tx.getAccountType());
        assertEquals("amazon-001", tx.getMessageId());
    }

    @Test
    void parse_paymentReceived() {
        // Amazon Pay format: "You have received Rs.1,000.00 from John using Amazon Pay on 12-Apr-2026."
        EmailMessage msg = EmailMessage.builder()
                .messageId("amazon-002")
                .sender("no-reply@amazon.in")
                .subject("You have received Rs.1,000.00 from John using Amazon Pay on 12-Apr-2026.")
                .body("")
                .receivedAt(Instant.parse("2026-04-12T11:00:00Z"))
                .emailSource(AMAZON_SOURCE)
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
                .messageId("amazon-003")
                .sender("no-reply@amazon.in")
                .subject("You have paid Rs.10,500.00 to BookMyShow using Amazon Pay on 12-Apr-2026.")
                .body("")
                .receivedAt(Instant.parse("2026-04-12T09:00:00Z"))
                .emailSource(AMAZON_SOURCE)
                .build();

        Optional<Transaction> result = parser.parse(msg);

        assertTrue(result.isPresent());
        assertEquals(new BigDecimal("10500.00"), result.get().getAmount());
        assertEquals(Transaction.Type.DEBIT, result.get().getType());
    }

    @Test
    void parse_returnsEmpty_forUnrecognisedSubject() {
        EmailMessage msg = EmailMessage.builder()
                .messageId("amazon-004")
                .sender("no-reply@amazon.in")
                .subject("Your Amazon order has been shipped.")
                .body("")
                .receivedAt(Instant.parse("2026-04-01T10:00:00Z"))
                .emailSource(AMAZON_SOURCE)
                .build();

        assertTrue(parser.parse(msg).isEmpty());
    }
}
