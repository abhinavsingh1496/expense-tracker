package org.example.parsers;

import org.example.core.domain.EmailMessage;
import org.example.core.domain.Transaction;
import org.example.core.port.TransactionParser;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class PhonePeParser implements TransactionParser {

    private static final Set<String> KNOWN_SENDERS = Set.of("noreply@phonepe.com");

    // "Rs.500.00 sent to Merchant via PhonePe on 12-Apr-2026..."
    private static final Pattern SENT_PATTERN = Pattern.compile(
            "Rs\\.([\\d,]+\\.\\d{2})\\s+sent\\s+to\\s+",
            Pattern.CASE_INSENSITIVE
    );

    // "Rs.1,000.00 received from John via PhonePe on 12-Apr-2026..."
    private static final Pattern RECEIVED_PATTERN = Pattern.compile(
            "Rs\\.([\\d,]+\\.\\d{2})\\s+received\\s+from\\s+",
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

        Matcher sent = SENT_PATTERN.matcher(subject);
        if (sent.find()) {
            return Optional.of(buildTransaction(msg, sent.group(1), Transaction.Type.DEBIT));
        }

        Matcher received = RECEIVED_PATTERN.matcher(subject);
        if (received.find()) {
            return Optional.of(buildTransaction(msg, received.group(1), Transaction.Type.CREDIT));
        }

        return Optional.empty();
    }

    private Transaction buildTransaction(EmailMessage msg, String rawAmount, Transaction.Type type) {
        BigDecimal amount = new BigDecimal(rawAmount.replace(",", ""));
        return Transaction.builder()
                .messageId(msg.getMessageId())
                .emailSource(msg.getEmailSource())
                .amount(amount)
                .type(type)
                .accountType(Transaction.AccountType.WALLET)
                .transactedAt(msg.getReceivedAt())
                .rawEmailSubject(msg.getSubject())
                .build();
    }
}

