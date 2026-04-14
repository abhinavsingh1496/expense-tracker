package org.example.core.domain;

public class TransactionFilter {

    private final String categoryId;
    private final Transaction.Type type;
    private final Transaction.AccountType accountType;

    private TransactionFilter(String categoryId, Transaction.Type type, Transaction.AccountType accountType) {
        this.categoryId = categoryId;
        this.type = type;
        this.accountType = accountType;
    }

    public static TransactionFilter all() {
        return new TransactionFilter(null, null, null);
    }

    public static TransactionFilter byType(Transaction.Type type) {
        return new TransactionFilter(null, type, null);
    }

    public String getCategoryId() { return categoryId; }
    public Transaction.Type getType() { return type; }
    public Transaction.AccountType getAccountType() { return accountType; }
}
