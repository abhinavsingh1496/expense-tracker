package org.example.cli;

import org.example.core.domain.EmailSource;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.util.Scanner;

import static org.junit.jupiter.api.Assertions.*;

class AddSourceCommandTest {

    // ---- IMAP ----

    @Test
    void addSource_imap_savesEmailSourceWithCorrectProvider() {
        InMemoryEmailSourceRepository repo = new InMemoryEmailSourceRepository();
        Scanner scanner = new Scanner("s3cr3t\n");

        ConfigCommand.AddSourceCommand cmd = new ConfigCommand.AddSourceCommand(repo, scanner);
        cmd.setProvider(EmailSource.Provider.IMAP);
        cmd.setEmail("user@example.com");
        cmd.setHost("imap.example.com");
        cmd.setPort(993);

        int exitCode = cmd.call();

        assertEquals(0, exitCode);
        assertEquals(1, repo.findAll().size());
        EmailSource saved = repo.findAll().get(0);
        assertEquals(EmailSource.Provider.IMAP, saved.getProvider());
        assertEquals("user@example.com", saved.getEmailAddress());
    }

    @Test
    void addSource_imap_configJsonContainsAllCredentials() {
        InMemoryEmailSourceRepository repo = new InMemoryEmailSourceRepository();
        Scanner scanner = new Scanner("mypassword\n");

        ConfigCommand.AddSourceCommand cmd = new ConfigCommand.AddSourceCommand(repo, scanner);
        cmd.setProvider(EmailSource.Provider.IMAP);
        cmd.setEmail("user@example.com");
        cmd.setHost("imap.example.com");
        cmd.setPort(993);

        cmd.call();

        String configJson = repo.findAll().get(0).getConfigJson();
        assertNotNull(configJson, "config JSON must be present");
        assertTrue(configJson.contains("imap.example.com"), "host must be in config");
        assertTrue(configJson.contains("993"), "port must be in config");
        assertTrue(configJson.contains("user@example.com"), "username must be in config");
        assertTrue(configJson.contains("mypassword"), "password must be in config");
    }

    @Test
    void addSource_imap_printsConfirmation() {
        InMemoryEmailSourceRepository repo = new InMemoryEmailSourceRepository();
        Scanner scanner = new Scanner("pass\n");

        ConfigCommand.AddSourceCommand cmd = new ConfigCommand.AddSourceCommand(repo, scanner);
        cmd.setProvider(EmailSource.Provider.IMAP);
        cmd.setEmail("user@example.com");
        cmd.setHost("imap.example.com");
        cmd.setPort(993);

        String output = captureOut(cmd::call);

        assertTrue(output.contains("user@example.com"), "output must mention the email");
    }

    @Test
    void addSource_imap_missingHostReturnsError() {
        InMemoryEmailSourceRepository repo = new InMemoryEmailSourceRepository();
        Scanner scanner = new Scanner("pass\n");

        ConfigCommand.AddSourceCommand cmd = new ConfigCommand.AddSourceCommand(repo, scanner);
        cmd.setProvider(EmailSource.Provider.IMAP);
        cmd.setEmail("user@example.com");
        // no host set

        int exitCode = cmd.call();

        assertEquals(1, exitCode);
        assertTrue(repo.findAll().isEmpty(), "nothing should be saved on error");
    }

    // ---- Gmail ----

    @Test
    void addSource_gmail_rejectsWithNotSupportedMessage() {
        InMemoryEmailSourceRepository repo = new InMemoryEmailSourceRepository();
        Scanner scanner = new Scanner("");

        ConfigCommand.AddSourceCommand cmd = new ConfigCommand.AddSourceCommand(repo, scanner);
        cmd.setProvider(EmailSource.Provider.GMAIL);
        cmd.setEmail("me@gmail.com");

        String output = captureOut(cmd::call);

        assertTrue(output.toLowerCase().contains("not") || output.toLowerCase().contains("unsupported"),
                "should indicate Gmail OAuth is not yet supported");
        assertTrue(repo.findAll().isEmpty(), "nothing should be saved");
    }

    // ---- helpers ----

    private String captureOut(Runnable action) {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        PrintStream original = System.out;
        System.setOut(new PrintStream(baos));
        try {
            action.run();
        } finally {
            System.setOut(original);
        }
        return baos.toString();
    }
}
