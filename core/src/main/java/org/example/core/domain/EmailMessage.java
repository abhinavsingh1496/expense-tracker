package org.example.core.domain;

import java.time.Instant;

public class EmailMessage {

    private final String messageId;
    private final String sender;
    private final String subject;
    private final String body;
    private final Instant receivedAt;
    private final EmailSource emailSource;

    private EmailMessage(Builder builder) {
        if (builder.messageId == null || builder.messageId.isBlank())
            throw new IllegalStateException("messageId is required");
        if (builder.sender == null || builder.sender.isBlank())
            throw new IllegalStateException("sender is required");
        if (builder.receivedAt == null)
            throw new IllegalStateException("receivedAt is required");
        this.messageId = builder.messageId;
        this.sender = builder.sender;
        this.subject = builder.subject != null ? builder.subject : "";
        this.body = builder.body != null ? builder.body : "";
        this.receivedAt = builder.receivedAt;
        this.emailSource = builder.emailSource;
    }

    public static Builder builder() {
        return new Builder();
    }

    public String getMessageId() {
        return messageId;
    }

    public String getSender() {
        return sender;
    }

    public String getSubject() {
        return subject;
    }

    public String getBody() {
        return body;
    }

    public Instant getReceivedAt() {
        return receivedAt;
    }

    public EmailSource getEmailSource() {
        return emailSource;
    }

    public static final class Builder {
        private String messageId;
        private String sender;
        private String subject;
        private String body;
        private Instant receivedAt;
        private EmailSource emailSource;

        public Builder messageId(String messageId) {
            this.messageId = messageId;
            return this;
        }

        public Builder sender(String sender) {
            this.sender = sender;
            return this;
        }

        public Builder subject(String subject) {
            this.subject = subject;
            return this;
        }

        public Builder body(String body) {
            this.body = body;
            return this;
        }

        public Builder receivedAt(Instant receivedAt) {
            this.receivedAt = receivedAt;
            return this;
        }

        public Builder emailSource(EmailSource emailSource) {
            this.emailSource = emailSource;
            return this;
        }

        public EmailMessage build() {
            return new EmailMessage(this);
        }
    }
}
