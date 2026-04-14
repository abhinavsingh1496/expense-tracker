package org.example.cli;

import picocli.CommandLine;
import picocli.CommandLine.Command;

@Command(
        name = "expense-tracker",
        mixinStandardHelpOptions = true,
        version = "1.0",
        description = "Personal expense tracker — fetch, parse, and analyse transaction emails.",
        subcommands = { CommandLine.HelpCommand.class }
)
public class Main implements Runnable {

    @Override
    public void run() {
        CommandLine.usage(this, System.out);
    }

    public static void main(String[] args) {
        System.exit(new CommandLine(new Main()).execute(args));
    }
}
