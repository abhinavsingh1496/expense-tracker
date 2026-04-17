package org.example.storage;

import org.example.core.domain.EmailSource;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.sql.DataSource;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MySqlEmailSourceRepositoryTest {

    private static DataSource ds;
    private MySqlEmailSourceRepository repo;

    @BeforeAll
    static void setUpSchema() throws Exception {
        ds = H2TestSupport.createDataSource("emailsourcetest");
        H2TestSupport.createSchema(ds);
    }

    @BeforeEach
    void setUp() throws Exception {
        H2TestSupport.clearTables(ds);
        repo = new MySqlEmailSourceRepository(ds);
    }

    @Test
    void findAll_returnsEmpty_whenNoSources() {
        assertTrue(repo.findAll().isEmpty());
    }

    @Test
    void save_andFindAll_roundTrips() {
        repo.save(new EmailSource(EmailSource.Provider.GMAIL, "me@gmail.com", "Me"));

        List<EmailSource> all = repo.findAll();

        assertEquals(1, all.size());
        assertEquals("me@gmail.com", all.get(0).getEmailAddress());
        assertEquals(EmailSource.Provider.GMAIL, all.get(0).getProvider());
        assertEquals("Me", all.get(0).getDisplayName());
    }

    @Test
    void save_isIdempotent_onDuplicateEmail() {
        EmailSource source = new EmailSource(EmailSource.Provider.GMAIL, "me@gmail.com", "Me");
        repo.save(source);
        repo.save(source);

        assertEquals(1, repo.findAll().size());
    }

    @Test
    void findByEmail_returnsSource_whenExists() {
        repo.save(new EmailSource(EmailSource.Provider.IMAP, "work@company.com", "Work"));

        Optional<EmailSource> found = repo.findByEmail("work@company.com");

        assertTrue(found.isPresent());
        assertEquals(EmailSource.Provider.IMAP, found.get().getProvider());
    }

    @Test
    void findByEmail_returnsEmpty_whenNotExists() {
        assertTrue(repo.findByEmail("nobody@nowhere.com").isEmpty());
    }

    @Test
    void save_updatesDisplayName_onDuplicate() {
        EmailSource source = new EmailSource(EmailSource.Provider.GMAIL, "me@gmail.com", "Old Name");
        repo.save(source);

        EmailSource updated = new EmailSource(source.getId(), EmailSource.Provider.GMAIL, "me@gmail.com", "New Name", null);
        repo.save(updated);

        Optional<EmailSource> found = repo.findByEmail("me@gmail.com");
        assertTrue(found.isPresent());
        assertEquals("New Name", found.get().getDisplayName());
    }
}
