package org.example.cli;

import org.example.core.domain.Category;
import org.example.core.domain.Transaction;
import org.example.core.domain.TransactionFilter;
import org.example.core.repository.CategoryRepository;
import org.example.core.repository.TransactionRepository;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Scanner;
import java.util.UUID;
import java.util.concurrent.Callable;

@Command(name = "categorize", mixinStandardHelpOptions = true,
        description = "Categorize transactions manually")
public class CategorizeCommand implements Callable<Integer> {

    private static final java.time.format.DateTimeFormatter DATE_FMT =
            java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd").withZone(java.time.ZoneOffset.UTC);
    private final TransactionRepository transactionRepository;
    private final CategoryRepository categoryRepository;
    private final Scanner scanner;
    @Option(names = "--interactive",
            description = "Fuzzy-search transactions by merchant/amount/date and update category interactively")
    private boolean interactive;
    @Option(names = "--id", description = "Transaction UUID to categorize")
    private String id;
    @Option(names = "--category", description = "Category name to assign")
    private String category;
    @Option(names = {"--sub-category", "--subcategory"}, description = "Subcategory to assign")
    private String subCategory;

    /**
     * Production constructor.
     */
    public CategorizeCommand(TransactionRepository transactionRepository,
                             CategoryRepository categoryRepository,
                             Scanner scanner) {
        this.transactionRepository = transactionRepository;
        this.categoryRepository = categoryRepository;
        this.scanner = scanner;
    }

    /**
     * Test constructor — also sets the interactive flag directly.
     */
    CategorizeCommand(TransactionRepository transactionRepository,
                      CategoryRepository categoryRepository,
                      Scanner scanner,
                      boolean interactive) {
        this(transactionRepository, categoryRepository, scanner);
        this.interactive = interactive;
    }

    /**
     * Package-visible setters for unit testing the --id path.
     */
    void setId(String id) {
        this.id = id;
    }

    void setCategory(String category) {
        this.category = category;
    }

    void setSubCategory(String subCategory) {
        this.subCategory = subCategory;
    }

    @Override
    public Integer call() {
        if (interactive) return runInteractive();
        return runById();
    }

    private Integer runInteractive() {
        System.out.print("Search (merchant / amount / date): ");
        String query = scanner.nextLine();

        List<Transaction> all = transactionRepository.findByDateRange(Instant.EPOCH, Instant.now(), TransactionFilter.all());
        List<Transaction> matches = fuzzySearch(all, query);

        if (matches.isEmpty()) {
            System.out.println("No transactions found.");
            return 0;
        }

        for (int i = 0; i < matches.size(); i++) {
            Transaction t = matches.get(i);
            String date = DATE_FMT.format(t.getTransactedAt());
            String merchant = t.getMerchant() != null ? t.getMerchant() : "\u2014";
            System.out.printf("%3d. [%s]  %-8s  %-24s  %s%n",
                    i + 1, date, t.getType(), merchant, t.getAmount());
        }

        System.out.print("\nSelect transaction number (0 to cancel): ");
        int txnChoice;
        try {
            txnChoice = Integer.parseInt(scanner.nextLine().trim());
        } catch (NumberFormatException e) {
            System.err.println("Invalid input.");
            return 1;
        }

        if (txnChoice == 0 || txnChoice < 0 || txnChoice > matches.size()) {
            return 0;
        }

        Transaction selected = matches.get(txnChoice - 1);

        List<Category> categories = categoryRepository.findAll();
        System.out.println("\nCategories:");
        for (int i = 0; i < categories.size(); i++) {
            System.out.printf("%3d. %s%n", i + 1, categories.get(i).getName());
        }

        System.out.print("Select category number: ");
        int catChoice;
        try {
            catChoice = Integer.parseInt(scanner.nextLine().trim());
        } catch (NumberFormatException e) {
            System.err.println("Invalid input.");
            return 1;
        }

        if (catChoice < 1 || catChoice > categories.size()) {
            System.err.println("Invalid selection.");
            return 1;
        }

        Category selectedCategory = categories.get(catChoice - 1);

        System.out.print("Subcategory (leave blank to skip): ");
        String subCatInput = scanner.nextLine().trim();
        String subCatValue = subCatInput.isEmpty() ? null : subCatInput;

        transactionRepository.updateCategory(selected.getId(), selectedCategory.getId(), subCatValue);

        String subCatSuffix = subCatValue != null ? " / " + subCatValue : "";
        System.out.printf("Updated to '%s'%s%n", selectedCategory.getName(), subCatSuffix);

        return 0;
    }

    private Integer runById() {
        if (id == null || category == null) {
            System.err.println("--id and --category are required (or use --interactive)");
            return 1;
        }

        UUID uuid;
        try {
            uuid = UUID.fromString(id);
        } catch (IllegalArgumentException e) {
            System.err.println("Invalid UUID: " + id);
            return 1;
        }
        Optional<Category> found = categoryRepository.findByName(category);

        if (found.isEmpty()) {
            System.err.println("Category not found: " + category);
            return 1;
        }

        Category selectedCategory = found.get();
        transactionRepository.updateCategory(uuid, selectedCategory.getId(), subCategory);

        String subCatSuffix = subCategory != null ? " / " + subCategory : "";
        System.out.printf("Updated to '%s'%s%n", selectedCategory.getName(), subCatSuffix);

        return 0;
    }

    /**
     * Package-visible for unit testing.
     */
    List<Transaction> fuzzySearch(List<Transaction> transactions, String query) {
        String q = query.toLowerCase();
        return transactions.stream()
                .filter(t -> {
                    if (t.getMerchant() != null && t.getMerchant().toLowerCase().contains(q)) return true;
                    if (t.getDescription() != null && t.getDescription().toLowerCase().contains(q)) return true;
                    if (t.getAmount().toPlainString().contains(q)) return true;
                    return DATE_FMT.format(t.getTransactedAt()).contains(q);
                })
                .toList();
    }
}
