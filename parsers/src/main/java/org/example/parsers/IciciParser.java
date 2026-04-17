package org.example.parsers;

import org.example.core.domain.EmailMessage;
import org.example.core.domain.Transaction;
import org.example.core.port.TransactionParser;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class IciciParser implements TransactionParser {

    private static final Set<String> KNOWN_SENDERS = Set.of("alerts@icicibank.com");

    // "ICICI Bank Acct XX1234 debited for Rs 3,200.00 on ..."
    // "ICICI Bank Acct XX1234 credited for Rs 50,000.00 on ..."
    private static final Pattern SAVINGS_PATTERN = Pattern.compile(
            "ICICI Bank Acct\\s+\\S+\\s+(debited|credited)\\s+for\\s+(?:Rs\\.?|INR)\\s*([\\d,]+\\.\\d{2})\\s+on\\s",
            Pattern.CASE_INSENSITIVE
    );

    // "ICICI Bank Credit Card XX5678 used for Rs.1,499.00 at Netflix on ..."
    // "ICICI Bank Credit Card XX0001 used for INR 799.00 at Hotstar on ..."
    private static final Pattern CREDIT_CARD_PATTERN = Pattern.compile(
            "ICICI Bank Credit Card\\s+\\S+\\s+used for\\s+(?:Rs\\.?|INR)\\s*([\\d,]+\\.\\d{2})\\s+at\\s+(.+?)\\s+on\\s+",
            Pattern.CASE_INSENSITIVE
    );

    private static BigDecimal parseAmount(String raw) {
        return new BigDecimal(raw.replace(",", ""));
    }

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

        Optional<Transaction> savings = parseSavings(msg, subject);
        if (savings.isPresent()) return savings;

        return Optional.empty();
    }

    private Optional<Transaction> parseCreditCard(EmailMessage msg, String subject) {
        Matcher m = CREDIT_CARD_PATTERN.matcher(subject);
        if (!m.find()) return Optional.empty();

        BigDecimal amount = parseAmount(m.group(1));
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

        Transaction.Type type = m.group(1).equalsIgnoreCase("debited")
                ? Transaction.Type.DEBIT
                : Transaction.Type.CREDIT;
        BigDecimal amount = parseAmount(m.group(2));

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

