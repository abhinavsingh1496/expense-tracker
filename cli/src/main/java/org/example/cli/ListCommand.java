package org.example.cli;

import org.example.core.domain.Transaction;
import org.example.core.domain.TransactionFilter;
import org.example.core.repository.TransactionRepository;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.Callable;

@Command(
        name = "list",
        mixinStandardHelpOptions = true,
        description = "List transactions with optional filters"
)
public class ListCommand implements Callable<Integer> {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd").withZone(ZoneOffset.UTC);
    private final TransactionRepository transactionRepository;
    @Option(names = {"--from"}, description = "Start date (yyyy-MM-dd), default: start of current month")
    private String from;
    @Option(names = {"--to"}, description = "End date (yyyy-MM-dd), default: now")
    private String to;
    @Option(names = {"--category"}, description = "Filter by category ID")
    private String categoryId;
    @Option(names = {"--type"}, description = "Filter by type: DEBIT or CREDIT")
    private Transaction.Type type;
    @Option(names = {"--account-type"}, description = "Filter by account type: BANK, CREDIT_CARD, WALLET")
    private Transaction.AccountType accountType;
    @Option(names = {"--csv"}, description = "Output as CSV")
    private boolean csv;

    public ListCommand(TransactionRepository transactionRepository) {
        this.transactionRepository = transactionRepository;
    }

    void setCsv(boolean csv) {
        this.csv = csv;
    }

    void setFrom(String from) {
        this.from = from;
    }

    void setTo(String to) {
        this.to = to;
    }

    void setCategoryId(String categoryId) {
        this.categoryId = categoryId;
    }

    void setType(Transaction.Type type) {
        this.type = type;
    }

    void setAccountType(Transaction.AccountType accountType) {
        this.accountType = accountType;
    }

    @Override
    public Integer call() {
        Instant fromInstant = from != null
                ? LocalDate.parse(from).atStartOfDay(ZoneOffset.UTC).toInstant()
                : LocalDate.now(ZoneOffset.UTC).withDayOfMonth(1).atStartOfDay(ZoneOffset.UTC).toInstant();
        Instant toInstant = to != null
                ? LocalDate.parse(to).plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant()
                : Instant.now();

        TransactionFilter filter = new TransactionFilter(categoryId, type, accountType);
        List<Transaction> transactions = transactionRepository.findByDateRange(fromInstant, toInstant, filter);

        if (transactions.isEmpty()) {
            System.out.println("No transactions found.");
            return 0;
        }

        if (csv) {
            printCsv(transactions);
        } else {
            printTable(transactions);
        }
        return 0;
    }

    private void printTable(List<Transaction> transactions) {
        System.out.printf("%-12s  %-30s  %10s  %-3s  %-8s  %-11s  %-20s  %s%n",
                "DATE", "MERCHANT", "AMOUNT", "CCY", "TYPE", "ACCOUNT", "CATEGORY", "SUBCATEGORY");
        System.out.println("-".repeat(110));
        for (Transaction t : transactions) {
            System.out.printf("%-12s  %-30s  %10s  %-3s  %-8s  %-11s  %-20s  %s%n",
                    DATE_FMT.format(t.getTransactedAt()),
                    truncate(t.getMerchant(), 30),
                    t.getAmount().toPlainString(),
                    t.getCurrency(),
                    t.getType(),
                    t.getAccountType(),
                    t.getCategory() != null ? truncate(t.getCategory().getName(), 20) : "",
                    t.getSubCategory() != null ? t.getSubCategory() : "");
        }
    }

    private void printCsv(List<Transaction> transactions) {
        System.out.println("date,merchant,amount,currency,type,accountType,category,subCategory");
        for (Transaction t : transactions) {
            System.out.printf("%s,%s,%s,%s,%s,%s,%s,%s%n",
                    DATE_FMT.format(t.getTransactedAt()),
                    csvEscape(t.getMerchant()),
                    t.getAmount().toPlainString(),
                    t.getCurrency(),
                    t.getType(),
                    t.getAccountType(),
                    t.getCategory() != null ? csvEscape(t.getCategory().getName()) : "",
                    t.getSubCategory() != null ? csvEscape(t.getSubCategory()) : "");
        }
    }

    private String truncate(String s, int max) {
        if (s == null) return "";
        return s.length() <= max ? s : s.substring(0, max - 1) + "…";
    }

    private String csvEscape(String s) {
        if (s == null) return "";
        if (s.contains(",") || s.contains("\"") || s.contains("\n")) {
            return "\"" + s.replace("\"", "\"\"") + "\"";
        }
        return s;
    }
}
