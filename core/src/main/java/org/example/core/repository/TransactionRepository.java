package org.example.core.repository;

import org.example.core.domain.Transaction;
import org.example.core.domain.TransactionFilter;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface TransactionRepository {
    void saveAll(List<Transaction> transactions);

    boolean existsByMessageId(String messageId);

    List<Transaction> findByDateRange(Instant from, Instant to, TransactionFilter filter);

    void updateCategory(UUID id, UUID categoryId, String subCategory);
}
