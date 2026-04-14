package org.example.core.domain;

public record TransactionFilter(
        String categoryId,
        Transaction.Type type,
        Transaction.AccountType accountType
) {
    public static TransactionFilter all() {
        return new TransactionFilter(null, null, null);
    }

    public static TransactionFilter byType(Transaction.Type type) {
        return new TransactionFilter(null, type, null);
    }

    public static TransactionFilter byAccountType(Transaction.AccountType accountType) {
        return new TransactionFilter(null, null, accountType);
    }

    public static TransactionFilter byCategoryId(String categoryId) {
        return new TransactionFilter(categoryId, null, null);
    }
}
