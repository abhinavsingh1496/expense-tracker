package org.example.cli;

import org.example.core.repository.TransactionRepository;
import org.example.reporting.ReportGenerator;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

import java.awt.*;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.concurrent.Callable;
import java.util.function.Consumer;

@Command(name = "report", mixinStandardHelpOptions = true,
        description = "Generate an HTML expense report and open it in the default browser")
public class ReportCommand implements Callable<Integer> {

    private static final DateTimeFormatter DATE_FMT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private final TransactionRepository transactionRepository;
    private final Consumer<Path> browserOpener;
    @Option(names = "--from", description = "Start date (yyyy-MM-dd), defaults to 12 months ago")
    private String from;
    @Option(names = "--to", description = "End date (yyyy-MM-dd), defaults to today")
    private String to;
    @Option(names = "--output", description = "Output file path (defaults to a temp file)")
    private String output;

    /**
     * Production constructor — opens the browser via Desktop API.
     */
    public ReportCommand(TransactionRepository transactionRepository) {
        this(transactionRepository, ReportCommand::openInBrowser);
    }

    /**
     * Test constructor — caller supplies the browser-open action.
     */
    ReportCommand(TransactionRepository transactionRepository, Consumer<Path> browserOpener) {
        this.transactionRepository = transactionRepository;
        this.browserOpener = browserOpener;
    }

    private static void openInBrowser(Path path) {
        try {
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                Desktop.getDesktop().browse(path.toUri());
            } else {
                // Fallback: print URI so the user can open it manually
                System.out.println("Open in browser: " + path.toUri());
            }
        } catch (IOException e) {
            System.err.println("Could not open browser: " + e.getMessage());
            System.out.println("Open in browser: " + path.toUri());
        }
    }

    /**
     * Package-visible setters for unit testing.
     */
    void setFrom(String from) {
        this.from = from;
    }

    void setTo(String to) {
        this.to = to;
    }

    void setOutput(String output) {
        this.output = output;
    }

    @Override
    public Integer call() {
        Instant fromInstant = parseDate(from, LocalDate.now().minusMonths(12));
        Instant toInstant = parseDate(to, LocalDate.now());

        if (fromInstant == null || toInstant == null) return 1;

        Path outputPath;
        try {
            if (output != null) {
                outputPath = Path.of(output);
            } else {
                outputPath = Files.createTempFile("expense-report-", ".html");
            }
        } catch (IOException e) {
            System.err.println("Failed to create output file: " + e.getMessage());
            return 1;
        }

        ReportGenerator generator = new ReportGenerator(transactionRepository);
        try {
            generator.generate(fromInstant, toInstant, outputPath);
        } catch (IOException e) {
            System.err.println("Failed to generate report: " + e.getMessage());
            return 1;
        }

        System.out.println("Report written to: " + outputPath.toAbsolutePath());
        browserOpener.accept(outputPath);
        return 0;
    }

    private Instant parseDate(String value, LocalDate defaultDate) {
        if (value == null) return defaultDate.atStartOfDay(ZoneId.systemDefault()).toInstant();
        try {
            return LocalDate.parse(value, DATE_FMT).atStartOfDay(ZoneId.systemDefault()).toInstant();
        } catch (DateTimeParseException e) {
            System.err.println("Invalid date format (expected yyyy-MM-dd): " + value);
            return null;
        }
    }
}
