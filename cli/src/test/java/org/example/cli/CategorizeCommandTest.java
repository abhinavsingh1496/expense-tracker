package org.example.cli;

import org.example.core.domain.Category;
import org.example.core.domain.Transaction;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import java.util.Scanner;

import static org.junit.jupiter.api.Assertions.*;

class CategorizeCommandTest {

    // ---- fuzzySearch unit tests ----

    @Test
    void fuzzySearch_matchesMerchantCaseInsensitive() {
        InMemoryTransactionRepository txnRepo = new InMemoryTransactionRepository();
        InMemoryCategoryRepository catRepo = new InMemoryCategoryRepository();
        CategorizeCommand cmd = new CategorizeCommand(txnRepo, catRepo, new Scanner(""), true);

        UUID id = UUID.randomUUID();
        Transaction txn = TransactionFixtures.withMerchant(id, "Swiggy");
        List<Transaction> results = cmd.fuzzySearch(List.of(txn), "swiggy");

        assertEquals(1, results.size());
        assertEquals(id, results.get(0).getId());
    }

    @Test
    void fuzzySearch_matchesAmount() {
        InMemoryTransactionRepository txnRepo = new InMemoryTransactionRepository();
        InMemoryCategoryRepository catRepo = new InMemoryCategoryRepository();
        CategorizeCommand cmd = new CategorizeCommand(txnRepo, catRepo, new Scanner(""), true);

        UUID id = UUID.randomUUID();
        Transaction txn = TransactionFixtures.withAmount(id, "250.50");
        List<Transaction> results = cmd.fuzzySearch(List.of(txn), "250.50");

        assertEquals(1, results.size());
        assertEquals(id, results.get(0).getId());
    }

    @Test
    void fuzzySearch_matchesDate() {
        InMemoryTransactionRepository txnRepo = new InMemoryTransactionRepository();
        InMemoryCategoryRepository catRepo = new InMemoryCategoryRepository();
        CategorizeCommand cmd = new CategorizeCommand(txnRepo, catRepo, new Scanner(""), true);

        UUID id = UUID.randomUUID();
        Instant date = Instant.parse("2026-03-20T10:00:00Z");
        Transaction txn = TransactionFixtures.onDate(id, date);
        List<Transaction> results = cmd.fuzzySearch(List.of(txn), "2026-03-20");

        assertEquals(1, results.size());
        assertEquals(id, results.get(0).getId());
    }

    @Test
    void fuzzySearch_noMatchReturnsEmpty() {
        InMemoryTransactionRepository txnRepo = new InMemoryTransactionRepository();
        InMemoryCategoryRepository catRepo = new InMemoryCategoryRepository();
        CategorizeCommand cmd = new CategorizeCommand(txnRepo, catRepo, new Scanner(""), true);

        UUID id = UUID.randomUUID();
        Transaction txn = TransactionFixtures.withMerchant(id, "Swiggy");
        List<Transaction> results = cmd.fuzzySearch(List.of(txn), "zzznomatch");

        assertTrue(results.isEmpty());
    }

    // ---- interactive flow tests ----

    @Test
    void interactive_updatesTransactionCategoryWithNullSubcategoryWhenBlank() {
        InMemoryTransactionRepository txnRepo = new InMemoryTransactionRepository();
        InMemoryCategoryRepository catRepo = new InMemoryCategoryRepository();

        UUID txnId = UUID.randomUUID();
        txnRepo.add(TransactionFixtures.withMerchant(txnId, "Swiggy"));

        Category foodCat = TransactionFixtures.category("Food & Dining");
        catRepo.add(foodCat);

        // search "swiggy", select txn 1, select category 1, blank subcategory
        Scanner scanner = new Scanner("swiggy\n1\n1\n\n");
        CategorizeCommand cmd = new CategorizeCommand(txnRepo, catRepo, scanner, true);

        int exitCode = cmd.call();

        assertEquals(0, exitCode);
        assertEquals(foodCat.getId(), txnRepo.lastUpdatedCategoryId);
        assertNull(txnRepo.lastUpdatedSubCategory);
        assertEquals(txnId, txnRepo.getLastUpdatedId());
    }

    @Test
    void interactive_setsSubcategoryWhenProvided() {
        InMemoryTransactionRepository txnRepo = new InMemoryTransactionRepository();
        InMemoryCategoryRepository catRepo = new InMemoryCategoryRepository();

        UUID txnId = UUID.randomUUID();
        txnRepo.add(TransactionFixtures.withMerchant(txnId, "Amazon"));

        Category shoppingCat = TransactionFixtures.category("Shopping");
        catRepo.add(shoppingCat);

        // search "amazon", select txn 1, select category 1, subcategory "Electronics"
        Scanner scanner = new Scanner("amazon\n1\n1\nElectronics\n");
        CategorizeCommand cmd = new CategorizeCommand(txnRepo, catRepo, scanner, true);

        int exitCode = cmd.call();

        assertEquals(0, exitCode);
        assertEquals("Electronics", txnRepo.lastUpdatedSubCategory);
        assertEquals(txnId, txnRepo.getLastUpdatedId());
    }

    @Test
    void interactive_noMatchesPrintsMessageAndExitsCleanly() {
        InMemoryTransactionRepository txnRepo = new InMemoryTransactionRepository();
        InMemoryCategoryRepository catRepo = new InMemoryCategoryRepository();

        txnRepo.add(TransactionFixtures.withMerchant(UUID.randomUUID(), "Swiggy"));

        Scanner scanner = new Scanner("zzznomatch\n");
        CategorizeCommand cmd = new CategorizeCommand(txnRepo, catRepo, scanner, true);

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        PrintStream original = System.out;
        System.setOut(new PrintStream(baos));
        int exitCode;
        try {
            exitCode = cmd.call();
        } finally {
            System.setOut(original);
        }

        assertEquals(0, exitCode);
        assertTrue(baos.toString().contains("No transactions found"));
    }

    @Test
    void interactive_selectionZeroExitsWithoutUpdate() {
        InMemoryTransactionRepository txnRepo = new InMemoryTransactionRepository();
        InMemoryCategoryRepository catRepo = new InMemoryCategoryRepository();

        txnRepo.add(TransactionFixtures.withMerchant(UUID.randomUUID(), "Swiggy"));
        catRepo.add(TransactionFixtures.category("Food & Dining"));

        // search "swiggy", select 0 to cancel
        Scanner scanner = new Scanner("swiggy\n0\n");
        CategorizeCommand cmd = new CategorizeCommand(txnRepo, catRepo, scanner, true);

        int exitCode = cmd.call();

        assertEquals(0, exitCode);
        assertNull(txnRepo.lastUpdatedCategoryId);
    }
}
