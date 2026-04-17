package org.example.core;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AppConfigTest {

    @TempDir
    Path tmp;

    @Test
    void loadsAllPropertiesFromFile() throws IOException {
        Path cfg = tmp.resolve("config.properties");
        Files.writeString(cfg, """
                db.url=jdbc:mysql://localhost:3306/expenses
                db.username=root
                db.password=secret
                db.pool.size=10
                initial.sync.days=30
                """);

        AppConfig config = AppConfig.load(cfg);

        assertEquals("jdbc:mysql://localhost:3306/expenses", config.getDbUrl());
        assertEquals("root", config.getDbUsername());
        assertEquals("secret", config.getDbPassword());
        assertEquals(10, config.getDbPoolSize());
        assertEquals(30, config.getInitialSyncDays());
    }

    @Test
    void returnsDefaultsWhenOptionalKeysAbsent() throws IOException {
        Path cfg = tmp.resolve("config.properties");
        Files.writeString(cfg, "db.url=jdbc:mysql://localhost/test\n");

        AppConfig config = AppConfig.load(cfg);

        assertEquals("", config.getDbUsername());
        assertEquals("", config.getDbPassword());
        assertEquals(5, config.getDbPoolSize());
        assertEquals(90, config.getInitialSyncDays());
    }

    @Test
    void returnsDefaultsWhenFileDoesNotExist() {
        Path missing = tmp.resolve("nonexistent.properties");
        AppConfig config = AppConfig.load(missing);

        assertEquals(5, config.getDbPoolSize());
        assertEquals(90, config.getInitialSyncDays());
    }

    @Test
    void throwsWhenDbUrlMissing() throws IOException {
        Path cfg = tmp.resolve("config.properties");
        Files.writeString(cfg, "db.username=root\n");

        AppConfig config = AppConfig.load(cfg);

        assertThrows(IllegalStateException.class, config::getDbUrl);
    }

    @Test
    void asPropertiesContainsAllKeys() throws IOException {
        Path cfg = tmp.resolve("config.properties");
        Files.writeString(cfg, "db.url=jdbc:mysql://host/db\ndb.pool.size=3\n");

        AppConfig config = AppConfig.load(cfg);
        var props = config.asProperties();

        assertEquals("jdbc:mysql://host/db", props.getProperty("db.url"));
        assertEquals("3", props.getProperty("db.pool.size"));
    }
}
