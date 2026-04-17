package org.example.cli;

import org.example.core.domain.Transaction;
import org.example.core.domain.TransactionFilter;
import org.example.core.repository.TransactionRepository;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

class InMemoryTransactionRepository implements TransactionRepository {

    private final List<Transaction> transactions = new ArrayList<>();

    UUID lastUpdatedId;
    UUID lastUpdatedCategoryId;
    String lastUpdatedSubCategory;

    void add(Transaction... txns) {
        transactions.addAll(Arrays.asList(txns));
    }

    List<Transaction> findAll() {
        return new ArrayList<>(transactions);
    }

    @Override
    public List<Transaction> findByDateRange(Instant from, Instant to, TransactionFilter filter) {
        return new ArrayList<>(transactions);
    }

    @Override
    public void saveAll(List<Transaction> transactions) {
        this.transactions.addAll(transactions);
    }

    @Override
    public boolean existsByMessageId(String messageId) {
        return transactions.stream().anyMatch(t -> t.getMessageId().equals(messageId));
    }

    UUID getLastUpdatedId() {
        return lastUpdatedId;
    }

    UUID getLastUpdatedCategoryId() {
        return lastUpdatedCategoryId;
    }

    @Override
    public void updateCategory(UUID id, UUID categoryId, String subCategory) {
        this.lastUpdatedId = id;
        this.lastUpdatedCategoryId = categoryId;
        this.lastUpdatedSubCategory = subCategory;
    }
}
