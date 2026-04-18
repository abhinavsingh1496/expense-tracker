package org.example.cli;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.core.AppConfig;
import org.example.core.domain.EmailSource;
import org.example.core.port.EmailProvider;
import org.example.core.port.TransactionParser;
import org.example.core.repository.CategoryRepository;
import org.example.core.repository.EmailSourceRepository;
import org.example.core.repository.SyncWatermarkRepository;
import org.example.core.repository.TransactionRepository;
import org.example.emailproviders.GmailOAuthProvider;
import org.example.emailproviders.ImapEmailProvider;
import org.example.parsers.*;
import org.example.storage.*;
import org.flywaydb.core.Flyway;
import picocli.CommandLine;
import picocli.CommandLine.Command;

import javax.sql.DataSource;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Properties;
import java.util.Scanner;
import java.util.function.Function;

@Command(
        name = "expense-tracker",
        mixinStandardHelpOptions = true,
        version = "1.0",
        description = "Personal expense tracker — fetch, parse, and analyse transaction emails.",
        subcommands = {CategorizeCommand.class, ConfigCommand.class, ListCommand.class, ReportCommand.class, SyncCommand.class, CommandLine.HelpCommand.class}
)
public class Main implements Runnable {

    public static void main(String[] args) {
        AppConfig config = AppConfig.load();

        DataSource dataSource;
        try {
            dataSource = DataSourceFactory.create(config.asProperties());
            Flyway.configure()
                    .dataSource(dataSource)
                    .locations("classpath:db/migration")
                    .load()
                    .migrate();
        } catch (Exception e) {
            System.err.println("Database setup failed: " + e.getMessage());
            System.err.println("Ensure ~/.expense-tracker/config.properties has db.url, db.username, db.password.");
            System.exit(1);
            return;
        }

        EmailSourceRepository emailSourceRepo = new MySqlEmailSourceRepository(dataSource);
        CategoryRepository categoryRepo = new MySqlCategoryRepository(dataSource);
        TransactionRepository transactionRepo = new MySqlTransactionRepository(dataSource);
        SyncWatermarkRepository syncWatermarkRepo = new MySqlSyncWatermarkRepository(dataSource);

        List<TransactionParser> parsers = List.of(
                new HdfcParser(),
                new IciciParser(),
                new SbiParser(),
                new AxisParser(),
                new KotakParser(),
                new PhonePeParser(),
                new PaytmParser(),
                new AmazonPayParser()
        );

        Path tokenDir = Paths.get(System.getProperty("user.home"), ".expense-tracker", "tokens");
        ObjectMapper mapper = new ObjectMapper();
        Function<EmailSource, EmailProvider> providerFactory = source -> {
            if (source.getProvider() == EmailSource.Provider.GMAIL) {
                return new GmailOAuthProvider(source, tokenDir);
            }
            // IMAP — parse connection details from configJson
            Properties imapProps = new Properties();
            try {
                JsonNode node = mapper.readTree(source.getConfigJson());
                imapProps.setProperty("host", node.path("host").asText(""));
                imapProps.setProperty("port", node.path("port").asText("993"));
                imapProps.setProperty("username", node.path("username").asText(""));
                imapProps.setProperty("password", node.path("password").asText(""));
            } catch (Exception e) {
                throw new RuntimeException("Failed to parse IMAP config for " + source.getEmailAddress(), e);
            }
            return new ImapEmailProvider(source, imapProps);
        };

        CommandLine.IFactory factory = new CommandLine.IFactory() {
            @Override
            public <K> K create(Class<K> type) throws Exception {
                if (type == CategorizeCommand.class) {
                    @SuppressWarnings("unchecked")
                    K result = (K) new CategorizeCommand(transactionRepo, categoryRepo, new Scanner(System.in));
                    return result;
                }
                if (type == ConfigCommand.class) {
                    @SuppressWarnings("unchecked")
                    K result = (K) new ConfigCommand(emailSourceRepo, categoryRepo, UnsupportedConfigRepository.instance());
                    return result;
                }
                if (type == ConfigCommand.ListSourcesCommand.class) {
                    @SuppressWarnings("unchecked")
                    K result = (K) new ConfigCommand.ListSourcesCommand(emailSourceRepo);
                    return result;
                }
                if (type == ConfigCommand.ListRulesCommand.class) {
                    @SuppressWarnings("unchecked")
                    K result = (K) new ConfigCommand.ListRulesCommand(categoryRepo);
                    return result;
                }
                if (type == ConfigCommand.SetCommand.class) {
                    @SuppressWarnings("unchecked")
                    K result = (K) new ConfigCommand.SetCommand(UnsupportedConfigRepository.instance());
                    return result;
                }
                if (type == ListCommand.class) {
                    @SuppressWarnings("unchecked")
                    K result = (K) new ListCommand(transactionRepo);
                    return result;
                }
                if (type == ConfigCommand.AddRuleCommand.class) {
                    @SuppressWarnings("unchecked")
                    K result = (K) new ConfigCommand.AddRuleCommand(categoryRepo);
                    return result;
                }
                if (type == ReportCommand.class) {
                    @SuppressWarnings("unchecked")
                    K result = (K) new ReportCommand(transactionRepo);
                    return result;
                }
                if (type == SyncCommand.class) {
                    @SuppressWarnings("unchecked")
                    K result = (K) new SyncCommand(
                            emailSourceRepo,
                            syncWatermarkRepo,
                            transactionRepo,
                            categoryRepo,
                            providerFactory,
                            parsers,
                            config.getInitialSyncDays());
                    return result;
                }
                if (type == ConfigCommand.AddSourceCommand.class) {
                    @SuppressWarnings("unchecked")
                    K result = (K) new ConfigCommand.AddSourceCommand(emailSourceRepo, new Scanner(System.in));
                    return result;
                }
                return CommandLine.defaultFactory().create(type);
            }
        };
        System.exit(new CommandLine(new Main(), factory).execute(args));
    }

    @Override
    public void run() {
        CommandLine.usage(this, System.out);
    }
}
