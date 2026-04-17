package org.example.parsers;

import org.example.core.domain.EmailMessage;
import org.example.core.domain.Transaction;
import org.example.core.port.TransactionParser;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class KotakParser implements TransactionParser {

    private static final Set<String> KNOWN_SENDERS = Set.of("alerts@kotak.com");

    // "INR 1,500.00 debited from A/c XX1234 on 12-Apr-2026..."
    // "INR 25,000.00 credited to A/c XX1234 on 12-Apr-2026..."
    private static final Pattern ACCOUNT_PATTERN = Pattern.compile(
            "INR\\s+([\\d,]+\\.\\d{2})\\s+(debited|credited)\\s+(?:from|to)\\s+",
            Pattern.CASE_INSENSITIVE
    );

    @Override
    public boolean canParse(String senderEmail) {
        return KNOWN_SENDERS.contains(senderEmail.toLowerCase());
    }

    @Override
    public java.util.Set<String> getSenderAddresses() {
        return KNOWN_SENDERS;
    }

    @Override
    public Optional<Transaction> parse(EmailMessage msg) {
        Matcher m = ACCOUNT_PATTERN.matcher(msg.getSubject());
        if (!m.find()) return Optional.empty();

        BigDecimal amount = new BigDecimal(m.group(1).replace(",", ""));
        Transaction.Type type = m.group(2).equalsIgnoreCase("debited")
                ? Transaction.Type.DEBIT
                : Transaction.Type.CREDIT;

        return Optional.of(Transaction.builder()
                .messageId(msg.getMessageId())
                .emailSource(msg.getEmailSource())
                .amount(amount)
                .type(type)
                .accountType(Transaction.AccountType.BANK)
                .transactedAt(msg.getReceivedAt())
                .rawEmailSubject(msg.getSubject())
                .build());
    }
}

