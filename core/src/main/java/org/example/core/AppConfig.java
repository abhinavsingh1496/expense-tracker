package org.example.core;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;

/**
 * Loads application configuration from {@code ~/.expense-tracker/config.properties}.
 *
 * <p>Expected keys:
 * <ul>
 *   <li>{@code db.url}            – JDBC URL (required)</li>
 *   <li>{@code db.username}       – database username</li>
 *   <li>{@code db.password}       – database password</li>
 *   <li>{@code db.pool.size}      – HikariCP pool size (default 5)</li>
 *   <li>{@code initial.sync.days} – how many days back to sync on first run (default 90)</li>
 * </ul>
 */
public class AppConfig {

    public static final Path DEFAULT_CONFIG_PATH =
            Paths.get(System.getProperty("user.home"), ".expense-tracker", "config.properties");

    private final Properties props;

    private AppConfig(Properties props) {
        this.props = props;
    }

    /**
     * Loads config from the default location: {@code ~/.expense-tracker/config.properties}.
     */
    public static AppConfig load() {
        return load(DEFAULT_CONFIG_PATH);
    }

    /**
     * Loads config from the given path.
     */
    public static AppConfig load(Path path) {
        Properties props = new Properties();
        if (Files.exists(path)) {
            try (InputStream in = Files.newInputStream(path)) {
                props.load(in);
            } catch (IOException e) {
                throw new UncheckedIOException("Failed to load config from " + path, e);
            }
        }
        return new AppConfig(props);
    }

    /**
     * Returns the raw {@link Properties} for passing to {@code DataSourceFactory} etc.
     */
    public Properties asProperties() {
        Properties copy = new Properties();
        copy.putAll(props);
        return copy;
    }

    public String getDbUrl() {
        return require("db.url");
    }

    public String getDbUsername() {
        return props.getProperty("db.username", "");
    }

    public String getDbPassword() {
        return props.getProperty("db.password", "");
    }

    public int getDbPoolSize() {
        return Integer.parseInt(props.getProperty("db.pool.size", "5"));
    }

    public int getInitialSyncDays() {
        return Integer.parseInt(props.getProperty("initial.sync.days", "90"));
    }

    private String require(String key) {
        String value = props.getProperty(key);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("Required config key missing: " + key +
                    " (check " + DEFAULT_CONFIG_PATH + ")");
        }
        return value;
    }
}
