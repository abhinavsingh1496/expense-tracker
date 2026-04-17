package org.example.cli;

import org.example.core.domain.Transaction;
import org.example.core.domain.TransactionFilter;
import org.example.core.repository.TransactionRepository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Placeholder until the storage module provides a real implementation.
 */
class UnsupportedTransactionRepository implements TransactionRepository {

    private static final UnsupportedTransactionRepository INSTANCE = new UnsupportedTransactionRepository();

    private UnsupportedTransactionRepository() {
    }

    static UnsupportedTransactionRepository instance() {
        return INSTANCE;
    }

    @Override
    public void saveAll(List<Transaction> transactions) {
        throw new UnsupportedOperationException("storage module not wired");
    }

    @Override
    public boolean existsByMessageId(String messageId) {
        throw new UnsupportedOperationException("storage module not wired");
    }

    @Override
    public List<Transaction> findByDateRange(Instant from, Instant to, TransactionFilter filter) {
        throw new UnsupportedOperationException("storage module not wired");
    }

    @Override
    public void updateCategory(UUID id, UUID categoryId, String subCategory) {
        throw new UnsupportedOperationException("storage module not wired");
    }
}
