package org.example.cli;

import org.example.core.domain.Category;
import org.example.core.domain.Transaction;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertTrue;

class ListCommandTest {

    @Test
    void list_printsTransactionsInTabularFormat() {
        InMemoryTransactionRepository txRepo = new InMemoryTransactionRepository();
        UUID id = UUID.randomUUID();
        txRepo.add(TransactionFixtures.withMerchant(id, "Swiggy"));

        ListCommand cmd = new ListCommand(txRepo);

        String output = captureOut(() -> cmd.call());

        assertTrue(output.contains("Swiggy"), "should print merchant");
        assertTrue(output.contains("100.00"), "should print amount");
        assertTrue(output.contains("DEBIT"), "should print type");
    }

    @Test
    void list_emptyPrintsNoTransactions() {
        InMemoryTransactionRepository txRepo = new InMemoryTransactionRepository();
        ListCommand cmd = new ListCommand(txRepo);

        String output = captureOut(() -> cmd.call());

        assertTrue(output.contains("No transactions"), "should print no-transactions message");
    }

    @Test
    void list_csvModeOutputsHeader() {
        InMemoryTransactionRepository txRepo = new InMemoryTransactionRepository();
        txRepo.add(TransactionFixtures.withMerchant(UUID.randomUUID(), "Amazon"));

        ListCommand cmd = new ListCommand(txRepo);
        cmd.setCsv(true);

        String output = captureOut(() -> cmd.call());

        assertTrue(output.contains("date,merchant,amount,currency,type,accountType,category,subCategory"),
                "CSV output should have header row");
        assertTrue(output.contains("Amazon"), "CSV should contain merchant");
    }

    @Test
    void list_showsTransactionCategory() {
        InMemoryTransactionRepository txRepo = new InMemoryTransactionRepository();
        Category food = TransactionFixtures.category("Food & Dining");
        Transaction txn = Transaction.builder()
                .messageId("msg-1")
                .emailSource(emailSource())
                .amount(new BigDecimal("250.00"))
                .type(Transaction.Type.DEBIT)
                .accountType(Transaction.AccountType.BANK)
                .merchant("Zomato")
                .transactedAt(Instant.parse("2026-01-15T00:00:00Z"))
                .category(food)
                .subCategory("Delivery")
                .build();
        txRepo.add(txn);

        ListCommand cmd = new ListCommand(txRepo);

        String output = captureOut(() -> cmd.call());

        assertTrue(output.contains("Food & Dining"), "should print category");
        assertTrue(output.contains("Delivery"), "should print subCategory");
    }

    // ---- helpers ----

    private org.example.core.domain.EmailSource emailSource() {
        return new org.example.core.domain.EmailSource(
                UUID.randomUUID(), org.example.core.domain.EmailSource.Provider.GMAIL,
                "test@gmail.com", "Test", "{}");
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
