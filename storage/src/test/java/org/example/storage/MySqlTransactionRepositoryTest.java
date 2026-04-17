package org.example.storage;

import org.example.core.domain.EmailSource;
import org.example.core.domain.Transaction;
import org.example.core.domain.TransactionFilter;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class MySqlTransactionRepositoryTest {

    private static final EmailSource SOURCE = new EmailSource(
            UUID.randomUUID(), EmailSource.Provider.GMAIL, "me@gmail.com", "Test", null);
    private static DataSource ds;
    private MySqlTransactionRepository repo;

    @BeforeAll
    static void setUpSchema() throws Exception {
        ds = H2TestSupport.createDataSource("txtest");
        H2TestSupport.createSchema(ds);
        // Insert email source so FK works
        try (var c = ds.getConnection(); var s = c.createStatement()) {
            s.execute("INSERT INTO email_sources(id,provider,email_address,display_name) VALUES ('"
                    + SOURCE.getId() + "','GMAIL','me@gmail.com','Test')");
        }
    }

    @BeforeEach
    void setUp() throws Exception {
        H2TestSupport.clearTables(ds);
        // Re-insert source after clear
        try (var c = ds.getConnection(); var s = c.createStatement()) {
            s.execute("INSERT INTO email_sources(id,provider,email_address,display_name) VALUES ('"
                    + SOURCE.getId() + "','GMAIL','me@gmail.com','Test')");
        }
        repo = new MySqlTransactionRepository(ds);
    }

    private Transaction buildTx(String messageId, Instant transactedAt) {
        return Transaction.builder()
                .messageId(messageId)
                .emailSource(SOURCE)
                .amount(new BigDecimal("500.00"))
                .type(Transaction.Type.DEBIT)
                .accountType(Transaction.AccountType.BANK)
                .transactedAt(transactedAt)
                .rawEmailSubject("Test subject")
                .build();
    }

    @Test
    void existsByMessageId_returnsFalse_whenNotSaved() {
        assertFalse(repo.existsByMessageId("msg-001"));
    }

    @Test
    void saveAll_andExistsByMessageId_returnsTrue() {
        repo.saveAll(List.of(buildTx("msg-001", Instant.parse("2026-04-12T10:00:00Z"))));
        assertTrue(repo.existsByMessageId("msg-001"));
    }

    @Test
    void saveAll_skipsAlreadySavedMessageId() {
        Transaction tx = buildTx("msg-001", Instant.parse("2026-04-12T10:00:00Z"));
        repo.saveAll(List.of(tx));
        // Should not throw on duplicate
        repo.saveAll(List.of(tx));

        List<Transaction> found = repo.findByDateRange(
                Instant.parse("2026-04-01T00:00:00Z"),
                Instant.parse("2026-04-30T00:00:00Z"),
                TransactionFilter.all());
        assertEquals(1, found.size());
    }

    @Test
    void findByDateRange_returnsTransactionsInRange() {
        repo.saveAll(List.of(
                buildTx("msg-001", Instant.parse("2026-04-10T10:00:00Z")),
                buildTx("msg-002", Instant.parse("2026-04-15T10:00:00Z")),
                buildTx("msg-003", Instant.parse("2026-04-20T10:00:00Z"))
        ));

        List<Transaction> found = repo.findByDateRange(
                Instant.parse("2026-04-12T00:00:00Z"),
                Instant.parse("2026-04-18T00:00:00Z"),
                TransactionFilter.all());

        assertEquals(1, found.size());
        assertEquals("msg-002", found.get(0).getMessageId());
    }

    @Test
    void findByDateRange_filtersByType() {
        repo.saveAll(List.of(
                buildTx("msg-debit", Instant.parse("2026-04-12T10:00:00Z")),
                Transaction.builder()
                        .messageId("msg-credit")
                        .emailSource(SOURCE)
                        .amount(new BigDecimal("1000.00"))
                        .type(Transaction.Type.CREDIT)
                        .accountType(Transaction.AccountType.BANK)
                        .transactedAt(Instant.parse("2026-04-12T11:00:00Z"))
                        .rawEmailSubject("Credit subject")
                        .build()
        ));

        List<Transaction> debits = repo.findByDateRange(
                Instant.parse("2026-04-01T00:00:00Z"),
                Instant.parse("2026-04-30T00:00:00Z"),
                TransactionFilter.byType(Transaction.Type.DEBIT));

        assertEquals(1, debits.size());
        assertEquals("msg-debit", debits.get(0).getMessageId());
    }

    @Test
    void updateCategory_setsCategory() throws Exception {
        Transaction tx = buildTx("msg-001", Instant.parse("2026-04-12T10:00:00Z"));
        repo.saveAll(List.of(tx));

        // Insert a category
        UUID catId = UUID.randomUUID();
        try (var c = ds.getConnection(); var s = c.createStatement()) {
            s.execute("INSERT INTO categories(id,name,is_system) VALUES ('" + catId + "','Food',false)");
        }

        repo.updateCategory(tx.getId(), catId, "Restaurants");

        List<Transaction> found = repo.findByDateRange(
                Instant.parse("2026-04-01T00:00:00Z"),
                Instant.parse("2026-04-30T00:00:00Z"),
                TransactionFilter.all());

        assertEquals(1, found.size());
        assertNotNull(found.get(0).getCategory());
        assertEquals("Food", found.get(0).getCategory().getName());
        assertEquals("Restaurants", found.get(0).getSubCategory());
    }
}
