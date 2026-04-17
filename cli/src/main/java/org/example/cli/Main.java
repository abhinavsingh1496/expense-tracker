package org.example.cli;

import picocli.CommandLine;
import picocli.CommandLine.Command;

import java.util.List;
import java.util.Scanner;

@Command(
        name = "expense-tracker",
        mixinStandardHelpOptions = true,
        version = "1.0",
        description = "Personal expense tracker — fetch, parse, and analyse transaction emails.",
        subcommands = {CategorizeCommand.class, ConfigCommand.class, ListCommand.class, ReportCommand.class, SyncCommand.class, CommandLine.HelpCommand.class}
)
public class Main implements Runnable {

    public static void main(String[] args) {
        // CategorizeCommand requires injected deps — use a factory.
        // Real repos will be wired here once the storage module is built.
        // For now, the factory falls back to Picocli's default for all other commands.
        CommandLine.IFactory factory = new CommandLine.IFactory() {
            @Override
            public <K> K create(Class<K> type) throws Exception {
                if (type == CategorizeCommand.class) {
                    // Placeholder repos that throw UnsupportedOperationException.
                    // Will be replaced with real MySQL repos when storage module is added.
                    @SuppressWarnings("unchecked")
                    K result = (K) new CategorizeCommand(
                            UnsupportedTransactionRepository.instance(),
                            UnsupportedCategoryRepository.instance(),
                            new Scanner(System.in));
                    return result;
                }
                if (type == ConfigCommand.class) {
                    @SuppressWarnings("unchecked")
                    K result = (K) new ConfigCommand(
                            UnsupportedEmailSourceRepository.instance(),
                            UnsupportedCategoryRepository.instance(),
                            UnsupportedConfigRepository.instance());
                    return result;
                }
                if (type == ConfigCommand.ListSourcesCommand.class) {
                    @SuppressWarnings("unchecked")
                    K result = (K) new ConfigCommand.ListSourcesCommand(UnsupportedEmailSourceRepository.instance());
                    return result;
                }
                if (type == ConfigCommand.ListRulesCommand.class) {
                    @SuppressWarnings("unchecked")
                    K result = (K) new ConfigCommand.ListRulesCommand(UnsupportedCategoryRepository.instance());
                    return result;
                }
                if (type == ConfigCommand.SetCommand.class) {
                    @SuppressWarnings("unchecked")
                    K result = (K) new ConfigCommand.SetCommand(UnsupportedConfigRepository.instance());
                    return result;
                }
                if (type == ListCommand.class) {
                    @SuppressWarnings("unchecked")
                    K result = (K) new ListCommand(UnsupportedTransactionRepository.instance());
                    return result;
                }
                if (type == ConfigCommand.AddRuleCommand.class) {
                    @SuppressWarnings("unchecked")
                    K result = (K) new ConfigCommand.AddRuleCommand(UnsupportedCategoryRepository.instance());
                    return result;
                }
                if (type == ReportCommand.class) {
                    @SuppressWarnings("unchecked")
                    K result = (K) new ReportCommand(UnsupportedTransactionRepository.instance());
                    return result;
                }
                if (type == SyncCommand.class) {
                    @SuppressWarnings("unchecked")
                    K result = (K) new SyncCommand(
                            UnsupportedEmailSourceRepository.instance(),
                            UnsupportedSyncWatermarkRepository.instance(),
                            UnsupportedTransactionRepository.instance(),
                            UnsupportedCategoryRepository.instance(),
                            source -> {
                                throw new UnsupportedOperationException("email-providers module not wired");
                            },
                            List.of(),
                            90);
                    return result;
                }
                if (type == ConfigCommand.AddSourceCommand.class) {
                    @SuppressWarnings("unchecked")
                    K result = (K) new ConfigCommand.AddSourceCommand(
                            UnsupportedEmailSourceRepository.instance(),
                            new Scanner(System.in));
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
