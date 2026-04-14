package org.example.cli;

import picocli.CommandLine;
import picocli.CommandLine.Command;

import java.util.Scanner;

@Command(
        name = "expense-tracker",
        mixinStandardHelpOptions = true,
        version = "1.0",
        description = "Personal expense tracker — fetch, parse, and analyse transaction emails.",
        subcommands = { CategorizeCommand.class, CommandLine.HelpCommand.class }
)
public class Main implements Runnable {

    @Override
    public void run() {
        CommandLine.usage(this, System.out);
    }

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
                return CommandLine.defaultFactory().create(type);
            }
        };
        System.exit(new CommandLine(new Main(), factory).execute(args));
    }
}
