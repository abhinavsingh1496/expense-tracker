package org.example.core.port;

import org.example.core.domain.EmailMessage;
import org.example.core.domain.Transaction;

import java.util.Optional;

public interface TransactionParser {
    boolean canParse(String senderEmail);
    Optional<Transaction> parse(EmailMessage msg);
}
