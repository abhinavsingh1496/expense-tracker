package org.example.parsers;

import org.example.core.domain.EmailMessage;
import org.example.core.domain.EmailSource;
import org.example.core.domain.Transaction;
import org.example.core.port.TransactionParser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class ParserRegistryTest {

    private ParserRegistry registry;
    private static final EmailSource SOURCE = new EmailSource(
            EmailSource.Provider.GMAIL, "me@gmail.com", "Test");

    @BeforeEach
    void setUp() {
        registry = new ParserRegistry();
    }

    @Test
    void findParser_returnsEmpty_whenRegistryIsEmpty() {
        assertTrue(registry.findParser("alerts@kotak.com").isEmpty());
    }

    @Test
    void findParser_returnsParser_forRegisteredSender() {
        KotakParser kotakParser = new KotakParser();
        registry.register(kotakParser);

        Optional<TransactionParser> found = registry.findParser("alerts@kotak.com");

        assertTrue(found.isPresent());
        assertSame(kotakParser, found.get());
    }

    @Test
    void findParser_returnsEmpty_forUnregisteredSender() {
        registry.register(new KotakParser());

        assertTrue(registry.findParser("alerts@axisbank.com").isEmpty());
    }

    @Test
    void findParser_isCaseInsensitive() {
        registry.register(new KotakParser());

        assertTrue(registry.findParser("ALERTS@KOTAK.COM").isPresent());
    }

    @Test
    void register_multipleParsersMappedCorrectly() {
        registry.register(new KotakParser());
        registry.register(new SbiParser());

        assertTrue(registry.findParser("alerts@kotak.com").isPresent());
        assertTrue(registry.findParser("sbialerts@sbi.co.in").isPresent());
        assertTrue(registry.findParser("alerts@axisbank.com").isEmpty());
    }

    @Test
    void findParser_routesEmailToCorrectParser() {
        registry.register(new KotakParser());
        registry.register(new SbiParser());

        EmailMessage msg = EmailMessage.builder()
                .messageId("sbi-001")
                .sender("sbialerts@sbi.co.in")
                .subject("Your A/c XXXXXXXX1234 is debited by Rs.1,500.00 on 12-Apr-2026 (Ref No 123).")
                .body("")
                .receivedAt(Instant.parse("2026-04-12T10:00:00Z"))
                .emailSource(SOURCE)
                .build();

        Optional<TransactionParser> parser = registry.findParser(msg.getSender());

        assertTrue(parser.isPresent());
        Optional<Transaction> tx = parser.get().parse(msg);
        assertTrue(tx.isPresent());
        assertEquals(Transaction.Type.DEBIT, tx.get().getType());
    }
}
