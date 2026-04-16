package org.example.storage;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import javax.sql.DataSource;
import java.util.Properties;

public class DataSourceFactory {

    public static DataSource create(Properties props) {
        String url = props.getProperty("db.url");
        if (url == null || url.isBlank()) {
            throw new IllegalArgumentException("db.url is required in config properties");
        }

        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(url);
        config.setUsername(props.getProperty("db.username", ""));
        config.setPassword(props.getProperty("db.password", ""));

        String poolSize = props.getProperty("db.pool.size");
        if (poolSize != null) {
            config.setMaximumPoolSize(Integer.parseInt(poolSize));
        }

        return new HikariDataSource(config);
    }
}
