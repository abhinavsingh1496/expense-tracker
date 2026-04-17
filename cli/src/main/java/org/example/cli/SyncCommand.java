package org.example.cli;

import org.example.core.CategoryEngine;
import org.example.core.domain.*;
import org.example.core.port.EmailProvider;
import org.example.core.port.TransactionParser;
import org.example.core.repository.CategoryRepository;
import org.example.core.repository.EmailSourceRepository;
import org.example.core.repository.SyncWatermarkRepository;
import org.example.core.repository.TransactionRepository;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.function.Function;

@Command(
        name = "sync",
        mixinStandardHelpOptions = true,
        description = "Fetch and parse transaction emails from all configured sources"
)
public class SyncCommand implements Callable<Integer> {

    private final EmailSourceRepository emailSourceRepository;
    private final SyncWatermarkRepository syncWatermarkRepository;
    private final TransactionRepository transactionRepository;
    private final CategoryRepository categoryRepository;
    private final Function<EmailSource, EmailProvider> providerFactory;
    private final List<TransactionParser> parsers;
    private final int initialSyncDays;
    @Option(names = {"--source"}, description = "Sync only this email address (default: all sources)")
    private String sourceEmail;

    public SyncCommand(EmailSourceRepository emailSourceRepository,
                       SyncWatermarkRepository syncWatermarkRepository,
                       TransactionRepository transactionRepository,
                       CategoryRepository categoryRepository,
                       Function<EmailSource, EmailProvider> providerFactory,
                       List<TransactionParser> parsers,
                       int initialSyncDays) {
        this.emailSourceRepository = emailSourceRepository;
        this.syncWatermarkRepository = syncWatermarkRepository;
        this.transactionRepository = transactionRepository;
        this.categoryRepository = categoryRepository;
        this.providerFactory = providerFactory;
        this.parsers = List.copyOf(parsers);
        this.initialSyncDays = initialSyncDays;
    }

    void setSourceEmail(String sourceEmail) {
        this.sourceEmail = sourceEmail;
    }

    @Override
    public Integer call() {
        List<EmailSource> sources = emailSourceRepository.findAll();
        if (sourceEmail != null) {
            sources = sources.stream()
                    .filter(s -> s.getEmailAddress().equalsIgnoreCase(sourceEmail))
                    .toList();
        }
        if (sources.isEmpty()) {
            System.out.println("No sources configured. Run 'config add-source' first.");
            return 0;
        }

        List<Category> categories = categoryRepository.findAll();
        CategoryEngine categoryEngine = new CategoryEngine(categories);

        int totalFetched = 0;
        int totalNew = 0;
        int totalSaved = 0;

        for (EmailSource source : sources) {
            SyncWatermark watermark = syncWatermarkRepository.findBySourceId(source.getId()).orElse(null);
            Instant since = watermark != null
                    ? watermark.getLastSyncedAt()
                    : Instant.now().minus(initialSyncDays, ChronoUnit.DAYS);

            System.out.printf("Syncing %s (since %s)...%n", source.getEmailAddress(), since);

            Instant syncStart = Instant.now();
            List<Transaction> toSave = new ArrayList<>();

            try (EmailProvider provider = providerFactory.apply(source)) {
                for (TransactionParser parser : parsers) {
                    for (String senderAddress : parser.getSenderAddresses()) {
                        List<EmailMessage> emails = provider.fetchSince(since, senderAddress).toList();
                        totalFetched += emails.size();
                        for (EmailMessage msg : emails) {
                            if (transactionRepository.existsByMessageId(msg.getMessageId())) {
                                continue;
                            }
                            totalNew++;
                            parser.parse(msg).ifPresent(tx -> {
                                categoryEngine.categorize(tx).ifPresent(cat -> tx.updateCategory(cat, null));
                                toSave.add(tx);
                            });
                        }
                    }
                }
            } catch (Exception e) {
                System.err.printf("Error syncing %s: %s%n", source.getEmailAddress(), e.getMessage());
                continue;
            }

            if (!toSave.isEmpty()) {
                transactionRepository.saveAll(toSave);
                totalSaved += toSave.size();
            }

            if (watermark == null) {
                syncWatermarkRepository.save(new SyncWatermark(source.getId(), syncStart));
            } else {
                watermark.setLastSyncedAt(syncStart);
                syncWatermarkRepository.save(watermark);
            }
        }

        System.out.printf("%nSync complete: fetched=%d  new=%d  saved=%d%n",
                totalFetched, totalNew, totalSaved);
        return 0;
    }
}
