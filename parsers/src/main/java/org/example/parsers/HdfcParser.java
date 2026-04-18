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
 * Parses HDFC Bank transaction alert emails from alerts@hdfcbank.net.
 *
 * Supported formats (matched against email body):
 *
 * UPI Debit:
 *   "Rs.5000.00 has been debited from account XXXX to VPA merchant@upi Merchant Name on 22-03-26."
 *
 * UPI Credit:
 *   "Rs. 6000.00 is successfully credited to your account **XXXX by VPA sender@upi SENDER NAME on 07-03-26."
 *
 * Credit Card Debit:
 *   "Rs.1234.00 is debited from your HDFC Bank Credit Card ending XXXX towards MERCHANT NAME on 07 Mar, 2026 at 07:34:54."
 */
public class HdfcParser implements TransactionParser {

    private static final Set<String> KNOWN_SENDERS = Set.of(
            "alerts@hdfcbank.net",
            "alerts@hdfcbank.bank.in",
            "noreply@hdfcbank.com"
    );

    // UPI Debit: Rs.5000.00 has been debited from account XXXX to VPA <vpa> <merchant> on <dd-MM-yy>
    private static final Pattern UPI_DEBIT = Pattern.compile(
            "Rs\\.\\s*([\\d,]+\\.\\d{2})\\s+has been debited from account\\s+\\S+\\s+to VPA\\s+\\S+\\s+(.+?)\\s+on\\s+(\\d{2}-\\d{2}-\\d{2})",
            Pattern.CASE_INSENSITIVE
    );

    // UPI Credit: Rs. 6000.00 is successfully credited to your account **XXXX by VPA <vpa> <merchant> on <dd-MM-yy>
    private static final Pattern UPI_CREDIT = Pattern.compile(
            "Rs\\.\\s*([\\d,]+\\.\\d{2})\\s+is successfully credited to your account\\s+\\S+\\s+by VPA\\s+\\S+\\s+(.+?)\\s+on\\s+(\\d{2}-\\d{2}-\\d{2})",
            Pattern.CASE_INSENSITIVE
    );

    // Credit Card: Rs.1234.00 is debited from your HDFC Bank Credit Card ending XXXX towards <merchant> on <dd MMM, yyyy>
    private static final Pattern CC_DEBIT = Pattern.compile(
            "Rs\\.\\s*([\\d,]+\\.\\d{2})\\s+is debited from your HDFC Bank Credit Card ending\\s+(\\d+)\\s+towards\\s+(.+?)\\s+on\\s+(\\d{2}\\s+\\w{3},\\s+\\d{4})",
            Pattern.CASE_INSENSITIVE
    );

    private static final DateTimeFormatter UPI_DATE_FMT = DateTimeFormatter.ofPattern("dd-MM-yy");
    private static final DateTimeFormatter CC_DATE_FMT = DateTimeFormatter.ofPattern("dd MMM, yyyy");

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

        Optional<Transaction> t = parseUpiDebit(msg, body);
        if (t.isPresent()) return t;

        t = parseUpiCredit(msg, body);
        if (t.isPresent()) return t;

        return parseCcDebit(msg, body);
    }

    private Optional<Transaction> parseUpiDebit(EmailMessage msg, String body) {
        Matcher m = UPI_DEBIT.matcher(body);
        if (!m.find()) return Optional.empty();

        BigDecimal amount = parseAmount(m.group(1));
        String merchant = m.group(2).trim();
        java.time.Instant date = parseDate(m.group(3), UPI_DATE_FMT, msg.getReceivedAt());

        return Optional.of(Transaction.builder()
                .messageId(msg.getMessageId())
                .emailSource(msg.getEmailSource())
                .amount(amount)
                .type(Transaction.Type.DEBIT)
                .accountType(Transaction.AccountType.BANK)
                .merchant(merchant)
                .transactedAt(date)
                .currency("INR")
                .rawEmailSubject(msg.getSubject())
                .build());
    }

    private Optional<Transaction> parseUpiCredit(EmailMessage msg, String body) {
        Matcher m = UPI_CREDIT.matcher(body);
        if (!m.find()) return Optional.empty();

        BigDecimal amount = parseAmount(m.group(1));
        String merchant = m.group(2).trim();
        java.time.Instant date = parseDate(m.group(3), UPI_DATE_FMT, msg.getReceivedAt());

        return Optional.of(Transaction.builder()
                .messageId(msg.getMessageId())
                .emailSource(msg.getEmailSource())
                .amount(amount)
                .type(Transaction.Type.CREDIT)
                .accountType(Transaction.AccountType.BANK)
                .merchant(merchant)
                .transactedAt(date)
                .currency("INR")
                .rawEmailSubject(msg.getSubject())
                .build());
    }

    private Optional<Transaction> parseCcDebit(EmailMessage msg, String body) {
        Matcher m = CC_DEBIT.matcher(body);
        if (!m.find()) return Optional.empty();

        BigDecimal amount = parseAmount(m.group(1));
        String merchant = m.group(3).trim();
        java.time.Instant date = parseDate(m.group(4), CC_DATE_FMT, msg.getReceivedAt());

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
