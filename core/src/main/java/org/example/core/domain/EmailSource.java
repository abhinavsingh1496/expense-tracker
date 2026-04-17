package org.example.core.domain;

import java.util.UUID;

public class EmailSource {

    private final UUID id;
    private final Provider provider;
    private final String emailAddress;
    private final String displayName;
    private String configJson;
    public EmailSource(UUID id, Provider provider, String emailAddress, String displayName, String configJson) {
        if (provider == null) throw new IllegalArgumentException("provider is required");
        if (emailAddress == null || emailAddress.isBlank())
            throw new IllegalArgumentException("emailAddress is required");
        this.id = id != null ? id : UUID.randomUUID();
        this.provider = provider;
        this.emailAddress = emailAddress;
        this.displayName = displayName;
        this.configJson = configJson;
    }

    public EmailSource(Provider provider, String emailAddress, String displayName) {
        this(null, provider, emailAddress, displayName, null);
    }

    public UUID getId() {
        return id;
    }

    public Provider getProvider() {
        return provider;
    }

    public String getEmailAddress() {
        return emailAddress;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getConfigJson() {
        return configJson;
    }

    public void setConfigJson(String configJson) {
        this.configJson = configJson;
    }

    public enum Provider {GMAIL, IMAP}
}
