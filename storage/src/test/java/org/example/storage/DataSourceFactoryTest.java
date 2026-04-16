package org.example.storage;

import org.junit.jupiter.api.Test;

import javax.sql.DataSource;
import java.sql.Connection;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.*;

class DataSourceFactoryTest {

    @Test
    void create_returnsWorkingDataSource_fromProperties() throws Exception {
        Properties props = new Properties();
        props.setProperty("db.url", "jdbc:h2:mem:dstest;DB_CLOSE_DELAY=-1");
        props.setProperty("db.username", "sa");
        props.setProperty("db.password", "");
        props.setProperty("db.pool.size", "2");

        DataSource ds = DataSourceFactory.create(props);

        assertNotNull(ds);
        try (Connection conn = ds.getConnection()) {
            assertTrue(conn.isValid(1));
        }
    }

    @Test
    void create_throwsIllegalArgument_whenUrlMissing() {
        Properties props = new Properties();
        props.setProperty("db.username", "sa");
        props.setProperty("db.password", "");

        assertThrows(IllegalArgumentException.class, () -> DataSourceFactory.create(props));
    }
}
