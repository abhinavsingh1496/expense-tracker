package org.example.parsers;

import org.example.core.domain.EmailMessage;
import org.example.core.domain.Transaction;
import org.example.core.port.TransactionParser;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class HdfcParser implements TransactionParser {

    private static final Set<String> KNOWN_SENDERS = Set.of(
            "alerts@hdfcbank.net",
            "noreply@hdfcbank.com"
    );

    // "HDFC Bank: INR 2,500.00 debited from A/c **1234 on ..."
    // "HDFC Bank: INR 15,000.00 credited to A/c **5678 on ..."
    private static final Pattern SAVINGS_PATTERN = Pattern.compile(
            "HDFC Bank:\\s+INR\\s+([\\d,]+\\.\\d{2})\\s+(debited|credited)",
            Pattern.CASE_INSENSITIVE
    );

    // "Alert : HDFC Bank Credit Card XX4321 has been used for INR 899.00 at Swiggy on ..."
    // "Alert : HDFC Bank Credit Card XX9999 has been used for Rs. 1,199.00 at Zomato on ..."
    private static final Pattern CREDIT_CARD_PATTERN = Pattern.compile(
            "HDFC Bank Credit Card\\s+\\S+\\s+has been used for\\s+(?:INR|Rs\\.?)\\s*([\\d,]+\\.\\d{2})\\s+at\\s+(.+?)\\s+on\\s+",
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

        BigDecimal amount = parseAmount(m.group(1));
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
