package org.example.reporting;

import org.example.core.domain.Transaction;
import org.example.core.domain.TransactionFilter;
import org.example.core.repository.TransactionRepository;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

class InMemoryTransactionRepository implements TransactionRepository {

    private final List<Transaction> transactions = new ArrayList<>();

    // Last updateCategory call info
    UUID lastUpdatedId;
    String lastUpdatedCategoryId;
    String lastUpdatedSubCategory;

    void add(Transaction... txns) {
        for (Transaction t : txns) {
            transactions.add(t);
        }
    }

    @Override
    public List<Transaction> findByDateRange(Instant from, Instant to, TransactionFilter filter) {
        // Note: TransactionFilter is intentionally not applied — ReportGenerator always passes
        // TransactionFilter.all(), so filtering is not needed for these tests.
        return transactions.stream()
                .filter(t -> !t.getTransactedAt().isBefore(from) && !t.getTransactedAt().isAfter(to))
                .toList();
    }

    @Override
    public void saveAll(List<Transaction> transactions) {
        this.transactions.addAll(transactions);
    }

    @Override
    public boolean existsByMessageId(String messageId) {
        return transactions.stream().anyMatch(t -> messageId.equals(t.getMessageId()));
    }

    @Override
    public void updateCategory(UUID id, String categoryId, String subCategory) {
        this.lastUpdatedId = id;
        this.lastUpdatedCategoryId = categoryId;
        this.lastUpdatedSubCategory = subCategory;
    }
}
