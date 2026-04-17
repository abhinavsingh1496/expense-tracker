package org.example.parsers;

import org.example.core.domain.EmailMessage;
import org.example.core.domain.Transaction;
import org.example.core.port.TransactionParser;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class AmazonPayParser implements TransactionParser {

    private static final Set<String> KNOWN_SENDERS = Set.of("no-reply@amazon.in");

    // "You have paid Rs.500.00 to Merchant using Amazon Pay on 12-Apr-2026."
    private static final Pattern PAID_PATTERN = Pattern.compile(
            "You have paid Rs\\.([\\d,]+\\.\\d{2})\\s+to\\s+",
            Pattern.CASE_INSENSITIVE
    );

    // "You have received Rs.1,000.00 from John using Amazon Pay on 12-Apr-2026."
    private static final Pattern RECEIVED_PATTERN = Pattern.compile(
            "You have received Rs\\.([\\d,]+\\.\\d{2})\\s+from\\s+",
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

        Matcher paid = PAID_PATTERN.matcher(subject);
        if (paid.find()) {
            return Optional.of(buildTransaction(msg, paid.group(1), Transaction.Type.DEBIT));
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

