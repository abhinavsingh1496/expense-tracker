package org.example.cli;

import org.example.core.domain.Category;
import org.example.core.domain.EmailSource;
import org.example.core.domain.Transaction;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

class TransactionFixtures {

    private static EmailSource emailSource() {
        return new EmailSource(UUID.randomUUID(), EmailSource.Provider.GMAIL, "test@gmail.com", "Test", "{}");
    }

    static Transaction withMerchant(UUID id, String merchant) {
        return Transaction.builder()
                .id(id)
                .messageId("msg-" + id)
                .emailSource(emailSource())
                .amount(new BigDecimal("100.00"))
                .type(Transaction.Type.DEBIT)
                .accountType(Transaction.AccountType.BANK)
                .merchant(merchant)
                .transactedAt(Instant.parse("2026-01-15T00:00:00Z"))
                .build();
    }

    static Transaction withAmount(UUID id, String amount) {
        return Transaction.builder()
                .id(id)
                .messageId("msg-" + id)
                .emailSource(emailSource())
                .amount(new BigDecimal(amount))
                .type(Transaction.Type.DEBIT)
                .accountType(Transaction.AccountType.BANK)
                .merchant("TestMerchant")
                .transactedAt(Instant.parse("2026-01-15T00:00:00Z"))
                .build();
    }

    static Transaction onDate(UUID id, Instant date) {
        return Transaction.builder()
                .id(id)
                .messageId("msg-" + id)
                .emailSource(emailSource())
                .amount(new BigDecimal("100.00"))
                .type(Transaction.Type.DEBIT)
                .accountType(Transaction.AccountType.BANK)
                .merchant("TestMerchant")
                .transactedAt(date)
                .build();
    }

    static Category category(String name) {
        return new Category(UUID.randomUUID(), name, false, null);
    }
}
