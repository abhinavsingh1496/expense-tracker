package org.example.cli;

import org.example.core.domain.*;
import org.example.core.port.EmailProvider;
import org.example.core.port.TransactionParser;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class SyncCommandTest {

    private static final EmailSource SOURCE =
            new EmailSource(UUID.randomUUID(), EmailSource.Provider.IMAP, "bank@example.com", "Bank", "{}");

    // ---- happy path ----

    @Test
    void sync_parsesEmailsAndSavesNewTransactions() {
        InMemoryEmailSourceRepository sources = new InMemoryEmailSourceRepository();
        sources.add(SOURCE);
        InMemorySyncWatermarkRepository watermarks = new InMemorySyncWatermarkRepository();
        InMemoryTransactionRepository txRepo = new InMemoryTransactionRepository();
        InMemoryCategoryRepository catRepo = new InMemoryCategoryRepository();

        EmailMessage msg = sampleEmail("msg-001", "alerts@bank.com");
        EmailProvider provider = stubProvider(msg);
        TransactionParser parser = stubParser("alerts@bank.com", msg, sampleTransaction(msg));

        SyncCommand cmd = new SyncCommand(sources, watermarks, txRepo, catRepo,
                s -> provider, List.of(parser), 30);

        cmd.call();

        assertEquals(1, txRepo.findAll().size(), "new transaction should be persisted");
    }

    @Test
    void sync_skipsDuplicateMessages() {
        InMemoryEmailSourceRepository sources = new InMemoryEmailSourceRepository();
        sources.add(SOURCE);
        InMemorySyncWatermarkRepository watermarks = new InMemorySyncWatermarkRepository();
        InMemoryTransactionRepository txRepo = new InMemoryTransactionRepository();
        InMemoryCategoryRepository catRepo = new InMemoryCategoryRepository();

        EmailMessage msg = sampleEmail("msg-dup", "alerts@bank.com");
        // Pre-populate repo so the message is already known
        txRepo.add(sampleTransaction(msg));

        EmailProvider provider = stubProvider(msg);
        TransactionParser parser = stubParser("alerts@bank.com", msg, sampleTransaction(msg));

        SyncCommand cmd = new SyncCommand(sources, watermarks, txRepo, catRepo,
                s -> provider, List.of(parser), 30);

        int before = txRepo.findAll().size();
        cmd.call();

        assertEquals(before, txRepo.findAll().size(), "duplicate must not be saved again");
    }

    @Test
    void sync_updatesWatermarkAfterRun() {
        InMemoryEmailSourceRepository sources = new InMemoryEmailSourceRepository();
        sources.add(SOURCE);
        InMemorySyncWatermarkRepository watermarks = new InMemorySyncWatermarkRepository();
        InMemoryTransactionRepository txRepo = new InMemoryTransactionRepository();
        InMemoryCategoryRepository catRepo = new InMemoryCategoryRepository();

        SyncCommand cmd = new SyncCommand(sources, watermarks, txRepo, catRepo,
                s -> stubProvider(), List.of(), 30);

        Instant before = Instant.now().minusSeconds(1);
        cmd.call();

        SyncWatermark wm = watermarks.findBySourceId(SOURCE.getId()).orElse(null);
        assertNotNull(wm, "watermark should be created after sync");
        assertTrue(wm.getLastSyncedAt().isAfter(before), "watermark time should be updated");
    }

    @Test
    void sync_printsSummaryWithCounts() {
        InMemoryEmailSourceRepository sources = new InMemoryEmailSourceRepository();
        sources.add(SOURCE);
        InMemorySyncWatermarkRepository watermarks = new InMemorySyncWatermarkRepository();
        InMemoryTransactionRepository txRepo = new InMemoryTransactionRepository();
        InMemoryCategoryRepository catRepo = new InMemoryCategoryRepository();

        EmailMessage newMsg = sampleEmail("msg-new", "alerts@bank.com");
        EmailMessage dupMsg = sampleEmail("msg-dup", "alerts@bank.com");
        txRepo.add(sampleTransaction(dupMsg));  // pre-existing

        TransactionParser parser = new TransactionParser() {
            public boolean canParse(String s) {
                return s.contains("bank.com");
            }

            public Optional<Transaction> parse(EmailMessage m) {
                return Optional.of(sampleTransaction(m));
            }

            public Set<String> getSenderAddresses() {
                return Set.of("alerts@bank.com");
            }
        };
        EmailProvider provider = stubProvider(newMsg, dupMsg);

        SyncCommand cmd = new SyncCommand(sources, watermarks, txRepo, catRepo,
                s -> provider, List.of(parser), 30);

        String output = captureOut(cmd::call);

        assertTrue(output.contains("1") || output.contains("new"), "summary should mention new transactions");
        assertTrue(output.contains("skip") || output.contains("dup") || output.contains("1"),
                "summary should mention skipped duplicates");
    }

    @Test
    void sync_usesInitialSyncDaysForFirstRun() {
        InMemoryEmailSourceRepository sources = new InMemoryEmailSourceRepository();
        sources.add(SOURCE);
        InMemorySyncWatermarkRepository watermarks = new InMemorySyncWatermarkRepository();
        InMemoryTransactionRepository txRepo = new InMemoryTransactionRepository();
        InMemoryCategoryRepository catRepo = new InMemoryCategoryRepository();

        List<Instant> capturedSince = new ArrayList<>();
        EmailProvider provider = new EmailProvider() {
            public Stream<EmailMessage> fetchSince(Instant since, String sender) {
                capturedSince.add(since);
                return Stream.empty();
            }

            public void close() {
            }
        };
        TransactionParser parser = new TransactionParser() {
            public boolean canParse(String s) {
                return true;
            }

            public Optional<Transaction> parse(EmailMessage m) {
                return Optional.empty();
            }

            public Set<String> getSenderAddresses() {
                return Set.of("alerts@bank.com");
            }
        };

        SyncCommand cmd = new SyncCommand(sources, watermarks, txRepo, catRepo,
                s -> provider, List.of(parser), 30);
        cmd.call();

        assertFalse(capturedSince.isEmpty(), "fetchSince should be called");
        Instant expectedEarliest = Instant.now().minus(31, ChronoUnit.DAYS);
        assertTrue(capturedSince.get(0).isAfter(expectedEarliest),
                "since date should be within 30 days for first run");
    }

    @Test
    void sync_usesExistingWatermarkWhenPresent() {
        InMemoryEmailSourceRepository sources = new InMemoryEmailSourceRepository();
        sources.add(SOURCE);
        InMemorySyncWatermarkRepository watermarks = new InMemorySyncWatermarkRepository();
        Instant watermarkTime = Instant.parse("2026-01-01T00:00:00Z");
        watermarks.save(new SyncWatermark(SOURCE.getId(), watermarkTime));
        InMemoryTransactionRepository txRepo = new InMemoryTransactionRepository();
        InMemoryCategoryRepository catRepo = new InMemoryCategoryRepository();

        List<Instant> capturedSince = new ArrayList<>();
        EmailProvider provider = new EmailProvider() {
            public Stream<EmailMessage> fetchSince(Instant since, String sender) {
                capturedSince.add(since);
                return Stream.empty();
            }

            public void close() {
            }
        };
        TransactionParser parser = new TransactionParser() {
            public boolean canParse(String s) {
                return true;
            }

            public Optional<Transaction> parse(EmailMessage m) {
                return Optional.empty();
            }

            public Set<String> getSenderAddresses() {
                return Set.of("alerts@bank.com");
            }
        };

        SyncCommand cmd = new SyncCommand(sources, watermarks, txRepo, catRepo,
                s -> provider, List.of(parser), 30);
        cmd.call();

        assertFalse(capturedSince.isEmpty());
        assertEquals(watermarkTime, capturedSince.get(0),
                "should use existing watermark time, not initial-sync-days");
    }

    @Test
    void sync_categorizesTransactionsUsingRules() {
        InMemoryEmailSourceRepository sources = new InMemoryEmailSourceRepository();
        sources.add(SOURCE);
        InMemorySyncWatermarkRepository watermarks = new InMemorySyncWatermarkRepository();
        InMemoryTransactionRepository txRepo = new InMemoryTransactionRepository();
        InMemoryCategoryRepository catRepo = new InMemoryCategoryRepository();

        Category food = TransactionFixtures.category("Food & Dining");
        food.addRule(new CategoryRule(CategoryRule.MatchType.MERCHANT, "Swiggy", null, 1));
        catRepo.add(food);

        EmailMessage msg = sampleEmail("msg-cat", "alerts@bank.com");
        Transaction tx = Transaction.builder()
                .messageId("msg-cat")
                .emailSource(SOURCE)
                .amount(new BigDecimal("200.00"))
                .type(Transaction.Type.DEBIT)
                .accountType(Transaction.AccountType.BANK)
                .merchant("Swiggy")
                .description("Food order")
                .transactedAt(Instant.now())
                .rawEmailSubject("Debit alert")
                .build();

        TransactionParser parser = new TransactionParser() {
            public boolean canParse(String s) {
                return s.contains("bank.com");
            }

            public Optional<Transaction> parse(EmailMessage m) {
                return Optional.of(tx);
            }

            public Set<String> getSenderAddresses() {
                return Set.of("alerts@bank.com");
            }
        };

        SyncCommand cmd = new SyncCommand(sources, watermarks, txRepo, catRepo,
                s -> stubProvider(msg), List.of(parser), 30);
        cmd.call();

        List<Transaction> saved = txRepo.findAll();
        assertEquals(1, saved.size());
        assertNotNull(saved.get(0).getCategory(), "transaction should be categorized");
        assertEquals("Food & Dining", saved.get(0).getCategory().getName());
    }

    // ---- helpers ----

    private EmailMessage sampleEmail(String messageId, String sender) {
        return EmailMessage.builder()
                .messageId(messageId)
                .sender(sender)
                .subject("Bank Alert")
                .body("You spent Rs.100")
                .receivedAt(Instant.now())
                .emailSource(SOURCE)
                .build();
    }

    private Transaction sampleTransaction(EmailMessage msg) {
        return Transaction.builder()
                .messageId(msg.getMessageId())
                .emailSource(SOURCE)
                .amount(new BigDecimal("100.00"))
                .type(Transaction.Type.DEBIT)
                .accountType(Transaction.AccountType.BANK)
                .merchant("TestMerchant")
                .description("Test")
                .transactedAt(Instant.now())
                .rawEmailSubject("Alert")
                .build();
    }

    private EmailProvider stubProvider(EmailMessage... messages) {
        return new EmailProvider() {
            public Stream<EmailMessage> fetchSince(Instant since, String sender) {
                return Arrays.stream(messages);
            }

            public void close() {
            }
        };
    }

    private TransactionParser stubParser(String senderEmail, EmailMessage msg, Transaction tx) {
        return new TransactionParser() {
            public boolean canParse(String s) {
                return s.equalsIgnoreCase(senderEmail);
            }

            public Optional<Transaction> parse(EmailMessage m) {
                return m.getMessageId().equals(msg.getMessageId()) ? Optional.of(tx) : Optional.empty();
            }

            public Set<String> getSenderAddresses() {
                return Set.of(senderEmail);
            }
        };
    }

    private String captureOut(Runnable action) {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        PrintStream original = System.out;
        System.setOut(new PrintStream(baos));
        try {
            action.run();
        } finally {
            System.setOut(original);
        }
        return baos.toString();
    }
}
