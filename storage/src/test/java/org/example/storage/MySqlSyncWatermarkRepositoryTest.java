package org.example.storage;

import org.example.core.domain.EmailSource;
import org.example.core.domain.SyncWatermark;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.sql.DataSource;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MySqlSyncWatermarkRepositoryTest {

    private static final EmailSource SOURCE = new EmailSource(
            UUID.randomUUID(), EmailSource.Provider.GMAIL, "sync@gmail.com", "Sync", null);
    private static DataSource ds;
    private MySqlSyncWatermarkRepository repo;

    @BeforeAll
    static void setUpSchema() throws Exception {
        ds = H2TestSupport.createDataSource("watermarktest");
        H2TestSupport.createSchema(ds);
        // Insert email source for FK
        new MySqlEmailSourceRepository(ds).save(SOURCE);
    }

    @BeforeEach
    void setUp() throws Exception {
        try (var c = ds.getConnection(); var s = c.createStatement()) {
            s.execute("SET REFERENTIAL_INTEGRITY FALSE");
            s.execute("DELETE FROM sync_watermarks");
            s.execute("SET REFERENTIAL_INTEGRITY TRUE");
        }
        repo = new MySqlSyncWatermarkRepository(ds);
    }

    @Test
    void findBySourceId_returnsEmpty_whenNoneExist() {
        assertTrue(repo.findBySourceId(SOURCE.getId()).isEmpty());
    }

    @Test
    void save_andFindBySourceId_roundTrips() {
        Instant now = Instant.parse("2026-04-15T10:00:00Z");
        repo.save(new SyncWatermark(SOURCE.getId(), now));

        Optional<SyncWatermark> found = repo.findBySourceId(SOURCE.getId());

        assertTrue(found.isPresent());
        assertEquals(SOURCE.getId(), found.get().getSourceId());
        assertEquals(now, found.get().getLastSyncedAt());
    }

    @Test
    void save_updatesLastSyncedAt_onDuplicate() {
        Instant first = Instant.parse("2026-04-14T00:00:00Z");
        Instant second = Instant.parse("2026-04-15T12:00:00Z");
        SyncWatermark watermark = new SyncWatermark(SOURCE.getId(), first);
        repo.save(watermark);

        SyncWatermark updated = new SyncWatermark(watermark.getId(), SOURCE.getId(), second);
        repo.save(updated);

        Optional<SyncWatermark> found = repo.findBySourceId(SOURCE.getId());
        assertTrue(found.isPresent());
        assertEquals(second, found.get().getLastSyncedAt());
    }

    @Test
    void findBySourceId_returnsEmpty_forUnknownSource() {
        assertTrue(repo.findBySourceId(UUID.randomUUID()).isEmpty());
    }
}
