package org.example.parsers;

import org.example.core.domain.EmailMessage;
import org.example.core.domain.Transaction;
import org.example.core.port.TransactionParser;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class SbiParser implements TransactionParser {

    private static final Set<String> KNOWN_SENDERS = Set.of("sbialerts@sbi.co.in");

    // "Your A/c XXXXXXXX1234 is debited by Rs.1,500.00 on 12-Apr-2026..."
    // "Your A/c XXXXXXXX1234 is credited by Rs.25,000.00 on 12-Apr-2026..."
    private static final Pattern ACCOUNT_PATTERN = Pattern.compile(
            "Your A/c\\s+\\S+\\s+is\\s+(debited|credited)\\s+by\\s+Rs\\.([\\d,]+\\.\\d{2})\\s+on\\s",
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

        Transaction.Type type = m.group(1).equalsIgnoreCase("debited")
                ? Transaction.Type.DEBIT
                : Transaction.Type.CREDIT;
        BigDecimal amount = new BigDecimal(m.group(2).replace(",", ""));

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

