package org.example.emailproviders;

import org.example.core.domain.EmailSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JsonFileEmailSourceRepositoryTest {

    @TempDir
    Path tempDir;

    private JsonFileEmailSourceRepository repo;

    @BeforeEach
    void setUp() {
        repo = new JsonFileEmailSourceRepository(tempDir.resolve("sources.json"));
    }

    @Test
    void findAll_returnsEmpty_whenFileDoesNotExist() {
        List<EmailSource> sources = repo.findAll();
        assertTrue(sources.isEmpty());
    }

    @Test
    void save_andFindAll_roundTripsBasicFields() {
        EmailSource source = new EmailSource(EmailSource.Provider.GMAIL, "user@gmail.com", "My Gmail");

        repo.save(source);
        List<EmailSource> sources = repo.findAll();

        assertEquals(1, sources.size());
        EmailSource loaded = sources.get(0);
        assertEquals(EmailSource.Provider.GMAIL, loaded.getProvider());
        assertEquals("user@gmail.com", loaded.getEmailAddress());
        assertEquals("My Gmail", loaded.getDisplayName());
    }

    @Test
    void save_persistsConfigJson() {
        EmailSource source = new EmailSource(EmailSource.Provider.GMAIL, "user@gmail.com", "My Gmail");
        source.setConfigJson("{\"token\":\"abc123\"}");

        repo.save(source);
        List<EmailSource> loaded = repo.findAll();

        assertEquals("{\"token\":\"abc123\"}", loaded.get(0).getConfigJson());
    }

    @Test
    void save_multipleSources_allPersistedAndLoaded() {
        repo.save(new EmailSource(EmailSource.Provider.GMAIL, "a@gmail.com", "Gmail A"));
        repo.save(new EmailSource(EmailSource.Provider.IMAP, "b@imap.com", "IMAP B"));

        List<EmailSource> sources = repo.findAll();

        assertEquals(2, sources.size());
        assertTrue(sources.stream().anyMatch(s -> s.getEmailAddress().equals("a@gmail.com")));
        assertTrue(sources.stream().anyMatch(s -> s.getEmailAddress().equals("b@imap.com")));
    }

    @Test
    void save_preservesId_acrossReload() {
        EmailSource source = new EmailSource(EmailSource.Provider.GMAIL, "user@gmail.com", "Test");
        repo.save(source);

        List<EmailSource> loaded = repo.findAll();
        assertEquals(source.getId(), loaded.get(0).getId());
    }

    @Test
    void save_appendsToExistingFile() {
        repo.save(new EmailSource(EmailSource.Provider.GMAIL, "first@gmail.com", "First"));

        // New repo instance on same file simulates second session
        JsonFileEmailSourceRepository repo2 = new JsonFileEmailSourceRepository(tempDir.resolve("sources.json"));
        repo2.save(new EmailSource(EmailSource.Provider.IMAP, "second@imap.com", "Second"));

        List<EmailSource> all = repo2.findAll();
        assertEquals(2, all.size());
    }
}
