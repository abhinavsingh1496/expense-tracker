package org.example.parsers;

import org.example.core.domain.EmailMessage;
import org.example.core.domain.Transaction;
import org.example.core.port.TransactionParser;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class PaytmParser implements TransactionParser {

    private static final Set<String> KNOWN_SENDERS = Set.of("noreply@paytm.com");

    // "Rs.500.00 debited from Paytm Wallet on 12-Apr-2026..."
    // "Rs.1,000.00 credited to Paytm Wallet on 12-Apr-2026..."
    private static final Pattern WALLET_PATTERN = Pattern.compile(
            "Rs\\.([\\d,]+\\.\\d{2})\\s+(debited|credited)\\s+(?:from|to)\\s+Paytm Wallet",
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
        Matcher m = WALLET_PATTERN.matcher(msg.getSubject());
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
                .accountType(Transaction.AccountType.WALLET)
                .transactedAt(msg.getReceivedAt())
                .rawEmailSubject(msg.getSubject())
                .build());
    }
}

