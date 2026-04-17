package org.example.core.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class Transaction {

    private final UUID id;
    private final String messageId;
    private final EmailSource emailSource;
    private final BigDecimal amount;
    private final String currency;
    private final Type type;
    private final AccountType accountType;
    private final String merchant;
    private final String description;
    private final Instant transactedAt;
    private final Map<String, String> metadata;
    private final String rawEmailSubject;
    private final Instant createdAt;
    private Category category;
    private String subCategory;
    private Transaction(Builder builder) {
        this.id = builder.id;
        this.messageId = builder.messageId;
        this.emailSource = builder.emailSource;
        this.amount = builder.amount;
        this.currency = builder.currency;
        this.type = builder.type;
        this.accountType = builder.accountType;
        this.merchant = builder.merchant;
        this.description = builder.description;
        this.transactedAt = builder.transactedAt;
        this.category = builder.category;
        this.subCategory = builder.subCategory;
        this.metadata = Collections.unmodifiableMap(new HashMap<>(builder.metadata));
        this.rawEmailSubject = builder.rawEmailSubject;
        this.createdAt = builder.createdAt;
    }

    public static Builder builder() {
        return new Builder();
    }

    public UUID getId() {
        return id;
    }

    public String getMessageId() {
        return messageId;
    }

    public EmailSource getEmailSource() {
        return emailSource;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getCurrency() {
        return currency;
    }

    public Type getType() {
        return type;
    }

    public AccountType getAccountType() {
        return accountType;
    }

    public String getMerchant() {
        return merchant;
    }

    public String getDescription() {
        return description;
    }

    public Instant getTransactedAt() {
        return transactedAt;
    }

    public Category getCategory() {
        return category;
    }

    public String getSubCategory() {
        return subCategory;
    }

    public Map<String, String> getMetadata() {
        return metadata;
    }

    public String getRawEmailSubject() {
        return rawEmailSubject;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void updateCategory(Category category, String subCategory) {
        this.category = category;
        this.subCategory = subCategory;
    }

    public enum Type {DEBIT, CREDIT}

    public enum AccountType {BANK, CREDIT_CARD, WALLET}

    public static final class Builder {
        private UUID id = UUID.randomUUID();
        private String messageId;
        private EmailSource emailSource;
        private BigDecimal amount;
        private String currency = "INR";
        private Type type;
        private AccountType accountType;
        private String merchant;
        private String description;
        private Instant transactedAt;
        private Category category;
        private String subCategory;
        private Map<String, String> metadata = new HashMap<>();
        private String rawEmailSubject;
        private Instant createdAt = Instant.now();

        public Builder id(UUID id) {
            this.id = id;
            return this;
        }

        public Builder messageId(String messageId) {
            this.messageId = messageId;
            return this;
        }

        public Builder emailSource(EmailSource emailSource) {
            this.emailSource = emailSource;
            return this;
        }

        public Builder amount(BigDecimal amount) {
            this.amount = amount;
            return this;
        }

        public Builder currency(String currency) {
            this.currency = currency;
            return this;
        }

        public Builder type(Type type) {
            this.type = type;
            return this;
        }

        public Builder accountType(AccountType accountType) {
            this.accountType = accountType;
            return this;
        }

        public Builder merchant(String merchant) {
            this.merchant = merchant;
            return this;
        }

        public Builder description(String description) {
            this.description = description;
            return this;
        }

        public Builder transactedAt(Instant transactedAt) {
            this.transactedAt = transactedAt;
            return this;
        }

        public Builder category(Category category) {
            this.category = category;
            return this;
        }

        public Builder subCategory(String subCategory) {
            this.subCategory = subCategory;
            return this;
        }

        public Builder metadata(Map<String, String> metadata) {
            this.metadata = metadata;
            return this;
        }

        public Builder rawEmailSubject(String rawEmailSubject) {
            this.rawEmailSubject = rawEmailSubject;
            return this;
        }

        public Builder createdAt(Instant createdAt) {
            this.createdAt = createdAt;
            return this;
        }

        public Transaction build() {
            if (messageId == null) throw new IllegalStateException("messageId is required");
            if (emailSource == null) throw new IllegalStateException("emailSource is required");
            if (amount == null) throw new IllegalStateException("amount is required");
            if (type == null) throw new IllegalStateException("type is required");
            if (accountType == null) throw new IllegalStateException("accountType is required");
            if (transactedAt == null) throw new IllegalStateException("transactedAt is required");
            return new Transaction(this);
        }
    }
}
