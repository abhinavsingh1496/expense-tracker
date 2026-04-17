package org.example.core.port;

import org.example.core.domain.EmailMessage;
import org.example.core.domain.Transaction;

import java.util.Optional;
import java.util.Set;

public interface TransactionParser {
    boolean canParse(String senderEmail);

    Optional<Transaction> parse(EmailMessage msg);

    /**
     * Returns the set of sender email addresses this parser can handle.
     */
    Set<String> getSenderAddresses();
}
