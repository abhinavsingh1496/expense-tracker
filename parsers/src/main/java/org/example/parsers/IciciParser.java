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
 * Parses ICICI Bank transaction alert emails.
 *
 * Senders:
 *   alert@icicibank.com        — savings/current account UPI/IMPS alerts
 *   credit_cards@icicibank.com — credit card transaction alerts
 *
 * Account debit:
 *   "Your ICICI Bank Account XXXXX has been debited with Rs. 5,000.00 on 16-Apr-26.
 *    Info: MMT*IMPS*XXXXXXXXXXXX*SENDER NAME*SBIN0000001."
 *
 * Account credit:
 *   "Your ICICI Bank Account XXXXX has been credited with Rs. 5,000.00 on 16-Apr-26.
 *    Info: MMT*IMPS*XXXXXXXXXXXX*IMPS transactio*SENDER NA*ME."
 *
 * Credit card:
 *   "Your ICICI Bank Credit Card XXXXX has been used for a transaction of INR 999.00
 *    on Apr 10, 2026 at 08:45:35. Info: MERCHANT NAME - ONLINE - IN."
 */
public class IciciParser implements TransactionParser {

    private static final Set<String> KNOWN_SENDERS = Set.of(
            "alert@icicibank.com",
            "credit_cards@icicibank.com"
    );

    // Account debit/credit: Rs. 40,000.00 on 16-Apr-26. Info: <info>.
    private static final Pattern ACCOUNT_PATTERN = Pattern.compile(
            "Your ICICI Bank Account\\s+\\S+\\s+has been (debited|credited) with Rs\\.\\s*([\\d,]+\\.\\d{2})\\s+on\\s+(\\d{2}-\\w{3}-\\d{2})\\." +
            "\\s+Info:\\s+(.+?)\\.",
            Pattern.CASE_INSENSITIVE
    );

    // Credit card: INR 1,498.48 on Apr 10, 2026 at HH:mm:ss. Info: <merchant>.
    private static final Pattern CC_PATTERN = Pattern.compile(
            "Your ICICI Bank Credit Card\\s+\\S+\\s+has been used for a transaction of INR\\s+([\\d,]+\\.\\d{2})\\s+on\\s+(\\w{3}\\s+\\d{1,2},\\s+\\d{4})\\s+at\\s+[\\d:]+\\.\\s+Info:\\s+(.+?)\\.",
            Pattern.CASE_INSENSITIVE
    );

    private static final DateTimeFormatter ACCOUNT_DATE_FMT = DateTimeFormatter.ofPattern("dd-MMM-yy");
    private static final DateTimeFormatter CC_DATE_FMT = DateTimeFormatter.ofPattern("MMM d, yyyy");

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

        Optional<Transaction> t = parseAccount(msg, body);
        if (t.isPresent()) return t;

        return parseCreditCard(msg, body);
    }

    private Optional<Transaction> parseAccount(EmailMessage msg, String body) {
        Matcher m = ACCOUNT_PATTERN.matcher(body);
        if (!m.find()) return Optional.empty();

        Transaction.Type type = m.group(1).equalsIgnoreCase("debited")
                ? Transaction.Type.DEBIT : Transaction.Type.CREDIT;
        BigDecimal amount = parseAmount(m.group(2));
        java.time.Instant date = parseDate(m.group(3), ACCOUNT_DATE_FMT, msg.getReceivedAt());
        String info = m.group(4).trim();
        String merchant = extractMerchantFromInfo(info);

        return Optional.of(Transaction.builder()
                .messageId(msg.getMessageId())
                .emailSource(msg.getEmailSource())
                .amount(amount)
                .type(type)
                .accountType(Transaction.AccountType.BANK)
                .merchant(merchant)
                .description(info)
                .transactedAt(date)
                .currency("INR")
                .rawEmailSubject(msg.getSubject())
                .build());
    }

    private Optional<Transaction> parseCreditCard(EmailMessage msg, String body) {
        Matcher m = CC_PATTERN.matcher(body);
        if (!m.find()) return Optional.empty();

        BigDecimal amount = parseAmount(m.group(1));
        java.time.Instant date = parseDate(m.group(2), CC_DATE_FMT, msg.getReceivedAt());
        String merchant = m.group(3).trim();

        return Optional.of(Transaction.builder()
                .messageId(msg.getMessageId())
                .emailSource(msg.getEmailSource())
                .amount(amount)
                .type(Transaction.Type.DEBIT)
                .accountType(Transaction.AccountType.CREDIT_CARD)
                .merchant(merchant)
                .transactedAt(date)
                .currency("INR")
                .rawEmailSubject(msg.getSubject())
                .build());
    }

    /**
     * ICICI Info field for UPI/IMPS looks like:
     *   "MMT*IMPS*XXXXXXXXXXXX*SENDER NAME*SBIN0000001"
     *   "UPI*VIVISH TEC*society.paymen*UPI*ICICI Bank*61003"
     * Returns the 2nd segment (index 1) as the most readable merchant name.
     */
    private String extractMerchantFromInfo(String info) {
        String[] parts = info.split("\\*");
        if (parts.length >= 2) {
            String candidate = parts[1].trim();
            if (!candidate.isBlank()) return candidate;
        }
        return info;
    }

    private static BigDecimal parseAmount(String raw) {
        return new BigDecimal(raw.replace(",", ""));
    }

    private static java.time.Instant parseDate(String raw, DateTimeFormatter fmt, java.time.Instant fallback) {
        try {
            return LocalDate.parse(raw.trim(), fmt).atStartOfDay(ZoneOffset.UTC).toInstant();
        } catch (DateTimeParseException e) {
            return fallback;
        }
    }
}
