package org.example.reporting;

import org.example.core.domain.Category;
import org.example.core.domain.EmailSource;
import org.example.core.domain.Transaction;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

class TransactionFixtures {

    private static final EmailSource EMAIL_SOURCE =
            new EmailSource(EmailSource.Provider.GMAIL, "test@example.com", "Test");

    static Transaction debit(String amount, String merchant, Instant date) {
        return Transaction.builder()
                .messageId("msg-" + UUID.randomUUID())
                .emailSource(EMAIL_SOURCE)
                .amount(new BigDecimal(amount))
                .type(Transaction.Type.DEBIT)
                .accountType(Transaction.AccountType.BANK)
                .merchant(merchant)
                .description("Debit from " + merchant)
                .transactedAt(date)
                .rawEmailSubject("Debit alert")
                .build();
    }

    static Transaction debitWithCategory(String amount, Category category, Instant date) {
        return Transaction.builder()
                .messageId("msg-" + UUID.randomUUID())
                .emailSource(EMAIL_SOURCE)
                .amount(new BigDecimal(amount))
                .type(Transaction.Type.DEBIT)
                .accountType(Transaction.AccountType.BANK)
                .merchant("Merchant-" + UUID.randomUUID())
                .description("Categorized debit")
                .transactedAt(date)
                .category(category)
                .rawEmailSubject("Debit alert")
                .build();
    }

    static Transaction debitWithCategoryAndSubcategory(String amount, Category category, String subCategory, Instant date) {
        return Transaction.builder()
                .messageId("msg-" + UUID.randomUUID())
                .emailSource(EMAIL_SOURCE)
                .amount(new BigDecimal(amount))
                .type(Transaction.Type.DEBIT)
                .accountType(Transaction.AccountType.BANK)
                .merchant("Merchant-" + UUID.randomUUID())
                .description("Categorized debit")
                .transactedAt(date)
                .category(category)
                .subCategory(subCategory)
                .rawEmailSubject("Debit alert")
                .build();
    }

    static Transaction debitWithAccountType(String amount, String merchant, Transaction.AccountType accountType, Instant date) {
        return Transaction.builder()
                .messageId("msg-" + UUID.randomUUID())
                .emailSource(EMAIL_SOURCE)
                .amount(new BigDecimal(amount))
                .type(Transaction.Type.DEBIT)
                .accountType(accountType)
                .merchant(merchant)
                .description("Debit from " + merchant)
                .transactedAt(date)
                .rawEmailSubject("Debit alert")
                .build();
    }

    static Transaction creditCard(String amount, String merchant, Instant date) {
        return Transaction.builder()
                .messageId("msg-" + UUID.randomUUID())
                .emailSource(EMAIL_SOURCE)
                .amount(new BigDecimal(amount))
                .type(Transaction.Type.DEBIT)
                .accountType(Transaction.AccountType.CREDIT_CARD)
                .merchant(merchant)
                .description("Debit from " + merchant)
                .transactedAt(date)
                .rawEmailSubject("Debit alert")
                .build();
    }

    static Transaction credit(String amount, Instant date) {
        return Transaction.builder()
                .messageId("msg-" + UUID.randomUUID())
                .emailSource(EMAIL_SOURCE)
                .amount(new BigDecimal(amount))
                .type(Transaction.Type.CREDIT)
                .accountType(Transaction.AccountType.BANK)
                .description("Credit received")
                .transactedAt(date)
                .rawEmailSubject("Credit alert")
                .build();
    }

    static Category category(String name) {
        return new Category(UUID.randomUUID(), name, false, null);
    }
}
