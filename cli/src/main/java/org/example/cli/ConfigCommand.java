package org.example.cli;

import org.example.core.domain.Category;
import org.example.core.domain.CategoryRule;
import org.example.core.domain.EmailSource;
import org.example.core.repository.CategoryRepository;
import org.example.core.repository.ConfigRepository;
import org.example.core.repository.EmailSourceRepository;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;

import java.util.List;
import java.util.Scanner;
import java.util.concurrent.Callable;

@Command(
        name = "config",
        mixinStandardHelpOptions = true,
        description = "Manage application configuration",
        subcommands = {
                ConfigCommand.AddSourceCommand.class,
                ConfigCommand.ListSourcesCommand.class,
                ConfigCommand.ListRulesCommand.class,
                ConfigCommand.SetCommand.class,
                ConfigCommand.AddRuleCommand.class
        }
)
public class ConfigCommand implements Runnable {

    private final EmailSourceRepository emailSourceRepository;
    private final CategoryRepository categoryRepository;
    private final ConfigRepository configRepository;

    public ConfigCommand(EmailSourceRepository emailSourceRepository,
                         CategoryRepository categoryRepository,
                         ConfigRepository configRepository) {
        this.emailSourceRepository = emailSourceRepository;
        this.categoryRepository = categoryRepository;
        this.configRepository = configRepository;
    }

    @Override
    public void run() {
        picocli.CommandLine.usage(this, System.out);
    }

    // -------------------------------------------------------------------------

    @Command(name = "add-source", mixinStandardHelpOptions = true,
            description = "Add an email source. IMAP prompts for a password; Gmail OAuth is not yet supported.")
    static class AddSourceCommand implements Callable<Integer> {

        private final EmailSourceRepository emailSourceRepository;
        private final Scanner scanner;
        @Option(names = {"--provider"}, required = true,
                description = "Email provider: IMAP or GMAIL")
        private EmailSource.Provider provider;
        @Option(names = {"--email"}, required = true,
                description = "Email address of this source (also used as IMAP username)")
        private String email;
        @Option(names = {"--host"}, description = "IMAP server hostname")
        private String host;
        @Option(names = {"--port"}, description = "IMAP port (default 993)", defaultValue = "993")
        private int port = 993;
        @Option(names = {"--display-name"}, description = "Optional display name")
        private String displayName;

        AddSourceCommand(EmailSourceRepository emailSourceRepository, Scanner scanner) {
            this.emailSourceRepository = emailSourceRepository;
            this.scanner = scanner;
        }

        void setProvider(EmailSource.Provider provider) {
            this.provider = provider;
        }

        void setEmail(String email) {
            this.email = email;
        }

        void setHost(String host) {
            this.host = host;
        }

        void setPort(int port) {
            this.port = port;
        }

        void setDisplayName(String displayName) {
            this.displayName = displayName;
        }

        @Override
        public Integer call() {
            String configJson;

            if (provider == EmailSource.Provider.GMAIL) {
                System.out.println("Gmail OAuth2 setup — you need a Google Cloud project with the Gmail API enabled.");
                System.out.println("Create OAuth2 Desktop credentials at: https://console.cloud.google.com/apis/credentials");
                System.out.print("Client ID: ");
                String clientId = scanner.nextLine().trim();
                System.out.print("Client Secret: ");
                String clientSecret = scanner.nextLine().trim();
                if (clientId.isEmpty() || clientSecret.isEmpty()) {
                    System.err.println("Client ID and Client Secret are required.");
                    return 1;
                }
                configJson = "{\"clientId\":\"" + clientId + "\",\"clientSecret\":\"" + clientSecret + "\"}";
            } else {
                // IMAP
                if (host == null || host.isBlank()) {
                    System.err.println("--host is required for IMAP sources.");
                    return 1;
                }
                System.out.print("Password: ");
                String password = scanner.nextLine().trim();
                configJson = "{\"host\":\"" + host + "\",\"port\":" + port
                        + ",\"username\":\"" + email + "\",\"password\":\"" + password + "\"}";
            }

            EmailSource source = new EmailSource(provider, email, displayName);
            source.setConfigJson(configJson);
            emailSourceRepository.save(source);
            System.out.printf("Added %s source: %s%n", provider, email);
            return 0;
        }
    }

    // -------------------------------------------------------------------------

    @Command(name = "list-sources", mixinStandardHelpOptions = true,
            description = "List configured email sources")
    static class ListSourcesCommand implements Callable<Integer> {

        private final EmailSourceRepository emailSourceRepository;

        ListSourcesCommand(EmailSourceRepository emailSourceRepository) {
            this.emailSourceRepository = emailSourceRepository;
        }

        @Override
        public Integer call() {
            List<EmailSource> sources = emailSourceRepository.findAll();
            if (sources.isEmpty()) {
                System.out.println("No sources configured.");
                return 0;
            }
            System.out.printf("%-36s  %-6s  %-30s  %s%n", "ID", "TYPE", "EMAIL", "DISPLAY NAME");
            System.out.println("-".repeat(90));
            for (EmailSource s : sources) {
                System.out.printf("%-36s  %-6s  %-30s  %s%n",
                        s.getId(), s.getProvider(), s.getEmailAddress(),
                        s.getDisplayName() != null ? s.getDisplayName() : "");
            }
            return 0;
        }
    }

    // -------------------------------------------------------------------------

    @Command(name = "list-rules", mixinStandardHelpOptions = true,
            description = "List categorization rules")
    static class ListRulesCommand implements Callable<Integer> {

        private final CategoryRepository categoryRepository;

        ListRulesCommand(CategoryRepository categoryRepository) {
            this.categoryRepository = categoryRepository;
        }

        @Override
        public Integer call() {
            List<Category> categories = categoryRepository.findAll();
            boolean hasRules = categories.stream().anyMatch(c -> !c.getRules().isEmpty());

            if (!hasRules) {
                System.out.println("No rules configured.");
                return 0;
            }
            System.out.printf("%-20s  %-10s  %-30s  %-12s  %s%n",
                    "CATEGORY", "MATCH TYPE", "PATTERN", "SUBCATEGORY", "PRIORITY");
            System.out.println("-".repeat(95));
            for (Category cat : categories) {
                for (CategoryRule r : cat.getRules()) {
                    System.out.printf("%-20s  %-10s  %-30s  %-12s  %d%n",
                            cat.getName(), r.getMatchType(), r.getPattern(),
                            r.getSubCategory() != null ? r.getSubCategory() : "",
                            r.getPriority());
                }
            }
            return 0;
        }
    }

    // -------------------------------------------------------------------------

    @Command(name = "set", mixinStandardHelpOptions = true,
            description = "Set a configuration property (key=value)")
    static class SetCommand implements Callable<Integer> {

        private final ConfigRepository configRepository;
        @Parameters(index = "0", description = "Property key", defaultValue = "")
        private String key;
        @Parameters(index = "1", description = "Property value", defaultValue = "")
        private String value;

        SetCommand(ConfigRepository configRepository) {
            this.configRepository = configRepository;
        }

        /**
         * Package-visible setters for unit testing.
         */
        void setKey(String key) {
            this.key = key;
        }

        void setValue(String value) {
            this.value = value;
        }

        @Override
        public Integer call() {
            configRepository.set(key, value);
            System.out.printf("Set %s = %s%n", key, value);
            return 0;
        }
    }

    // -------------------------------------------------------------------------

    @Command(name = "add-rule", mixinStandardHelpOptions = true,
            description = "Add a categorization rule")
    static class AddRuleCommand implements Callable<Integer> {

        private final CategoryRepository categoryRepository;
        @Option(names = {"--category"}, required = true, description = "Category name")
        private String categoryName;
        @Option(names = {"--match-type"}, required = true, description = "Match type: SENDER, MERCHANT, KEYWORD")
        private CategoryRule.MatchType matchType;
        @Option(names = {"--pattern"}, required = true, description = "Pattern to match")
        private String pattern;
        @Option(names = {"--sub-category"}, description = "Sub-category label")
        private String subCategory;
        @Option(names = {"--priority"}, description = "Priority (lower = higher priority, default 0)", defaultValue = "0")
        private int priority;

        AddRuleCommand(CategoryRepository categoryRepository) {
            this.categoryRepository = categoryRepository;
        }

        void setCategoryName(String categoryName) {
            this.categoryName = categoryName;
        }

        void setMatchType(CategoryRule.MatchType matchType) {
            this.matchType = matchType;
        }

        void setPattern(String pattern) {
            this.pattern = pattern;
        }

        void setSubCategory(String subCategory) {
            this.subCategory = subCategory;
        }

        void setPriority(int priority) {
            this.priority = priority;
        }

        @Override
        public Integer call() {
            Category category = categoryRepository.findByName(categoryName)
                    .orElseGet(() -> {
                        Category newCat = new Category(categoryName, false);
                        categoryRepository.save(newCat);
                        return newCat;
                    });
            CategoryRule rule = new CategoryRule(matchType, pattern, subCategory, priority);
            category.addRule(rule);
            categoryRepository.saveRule(rule);
            System.out.printf("Added %s rule '%s' to category '%s'%n", matchType, pattern, categoryName);
            return 0;
        }
    }
}
