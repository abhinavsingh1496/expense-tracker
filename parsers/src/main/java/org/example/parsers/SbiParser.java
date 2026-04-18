package org.example.parsers;

import org.example.core.domain.EmailMessage;
import org.example.core.domain.Transaction;
import org.example.core.port.TransactionParser;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Parses SBI transaction alert emails from cbsalerts.sbi@alerts.sbi.bank.in.
 *
 * Debit:
 *   "Your A/C XXXXXXXXXX Debited INR 5,000.00 on 16/04/26 -Transferred to Mr. ACCOUNT HOLDER. Avl Balance INR 10,000.00-SBI"
 *
 * Credit:
 *   "Your A/C XXXXXXXXXX Credited INR 5,000.00 on 16/04/26 -Deposit by transfer from Mr. ACCOUNT HOLDER. Avl Bal INR 15,000.00-SBI"
 */
public class SbiParser implements TransactionParser {

    private static final Set<String> KNOWN_SENDERS = Set.of(
            "cbsalerts.sbi@alerts.sbi.bank.in",
            "sbialerts@sbi.co.in"
    );

    // Your A/C XXXXXXXXXX Debited INR 5,000.00 on 01/01/26 -<description>. Avl
    private static final Pattern TXN_PATTERN = Pattern.compile(
            "Your A/C\\s+\\S+\\s+(Debited|Credited)\\s+INR\\s+([\\d,]+\\.\\d{2})\\s+on\\s+(\\d{2}/\\d{2}/\\d{2})\\s+-(.+?)\\. Avl",
            Pattern.CASE_INSENSITIVE
    );

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yy");

    @Override
    public boolean canParse(String senderEmail) {
        return KNOWN_SENDERS.contains(senderEmail.toLowerCase());
    }

    @Override
    public Set<String> getSenderAddresses() {
        return KNOWN_SENDERS;
    }

    @Override
    public Optional<Transaction> parse(EmailMessage msg) {
        String body = msg.getBody();
        if (body == null || body.isBlank()) return Optional.empty();

        Matcher m = TXN_PATTERN.matcher(body);
        if (!m.find()) return Optional.empty();

        Transaction.Type type = m.group(1).equalsIgnoreCase("Debited")
                ? Transaction.Type.DEBIT : Transaction.Type.CREDIT;
        BigDecimal amount = parseAmount(m.group(2));
        java.time.Instant date = parseDate(m.group(3), msg.getReceivedAt());
        String description = m.group(4).trim();
        String merchant = extractMerchant(description);

        return Optional.of(Transaction.builder()
                .messageId(msg.getMessageId())
                .emailSource(msg.getEmailSource())
                .amount(amount)
                .type(type)
                .accountType(Transaction.AccountType.BANK)
                .merchant(merchant)
                .description(description)
                .transactedAt(date)
                .currency("INR")
                .rawEmailSubject(msg.getSubject())
                .build());
    }

    /**
     * Extracts a readable merchant name from SBI description text.
     * "Transferred to Mr. JOHN DOE"  → "JOHN DOE"
     * "Deposit by transfer from Mr. JOHN DOE" → "JOHN DOE"
     * Falls back to the full description if no name is found.
     */
    private String extractMerchant(String description) {
        // Match the last word(s) after "Mr." or "Mrs." or "M/s"
        java.util.regex.Matcher m = Pattern.compile(
                "(?:Mr\\.|Mrs\\.|Ms\\.|M/s\\.?)\\s+(.+)$",
                Pattern.CASE_INSENSITIVE
        ).matcher(description.trim());
        if (m.find()) return m.group(1).trim();

        // "Transferred to <name>" or "from <name>"
        m = Pattern.compile("(?:to|from)\\s+([A-Z][A-Za-z\\s]+)$").matcher(description.trim());
        if (m.find()) return m.group(1).trim();

        return description;
    }

    private static BigDecimal parseAmount(String raw) {
        return new BigDecimal(raw.replace(",", ""));
    }

    private static java.time.Instant parseDate(String raw, java.time.Instant fallback) {
        try {
            return LocalDate.parse(raw.trim(), DATE_FMT).atStartOfDay(ZoneOffset.UTC).toInstant();
        } catch (DateTimeParseException e) {
            return fallback;
        }
    }
}
