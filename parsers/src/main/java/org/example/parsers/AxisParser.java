package org.example.parsers;

import org.example.core.domain.EmailMessage;
import org.example.core.domain.Transaction;
import org.example.core.port.TransactionParser;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class AxisParser implements TransactionParser {

    private static final Set<String> KNOWN_SENDERS = Set.of("alerts@axisbank.com");

    // "Rs.2,000.00 debited fr A/c XX1234 on 12-Apr-26.Info:..."
    // "Rs.10,000.00 credited to A/c XX1234 on 12-Apr-26.Info:..."
    private static final Pattern SAVINGS_PATTERN = Pattern.compile(
            "Rs\\.([\\d,]+\\.\\d{2})\\s+(debited|credited)\\s+(?:fr|to)\\s+A/c\\s+",
            Pattern.CASE_INSENSITIVE
    );

    // "Axis Bank: INR 599.00 spent on Credit Card XX5678 at Amazon on 12-Apr-2026."
    private static final Pattern CREDIT_CARD_PATTERN = Pattern.compile(
            "Axis Bank:\\s+INR\\s+([\\d,]+\\.\\d{2})\\s+spent on Credit Card\\s+\\S+\\s+at\\s+(.+?)\\s+on\\s+",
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
        String subject = msg.getSubject();

        Optional<Transaction> cc = parseCreditCard(msg, subject);
        if (cc.isPresent()) return cc;

        return parseSavings(msg, subject);
    }

    private Optional<Transaction> parseCreditCard(EmailMessage msg, String subject) {
        Matcher m = CREDIT_CARD_PATTERN.matcher(subject);
        if (!m.find()) return Optional.empty();

        BigDecimal amount = new BigDecimal(m.group(1).replace(",", ""));
        String merchant = m.group(2).trim();

        return Optional.of(Transaction.builder()
                .messageId(msg.getMessageId())
                .emailSource(msg.getEmailSource())
                .amount(amount)
                .type(Transaction.Type.DEBIT)
                .accountType(Transaction.AccountType.CREDIT_CARD)
                .merchant(merchant)
                .transactedAt(msg.getReceivedAt())
                .rawEmailSubject(subject)
                .build());
    }

    private Optional<Transaction> parseSavings(EmailMessage msg, String subject) {
        Matcher m = SAVINGS_PATTERN.matcher(subject);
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
                .rawEmailSubject(subject)
                .build());
    }
}

