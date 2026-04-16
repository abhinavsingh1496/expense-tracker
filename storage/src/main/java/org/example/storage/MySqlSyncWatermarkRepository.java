package org.example.storage;

import org.example.core.domain.SyncWatermark;
import org.example.core.repository.SyncWatermarkRepository;

import javax.sql.DataSource;
import java.sql.*;
import java.util.Optional;
import java.util.UUID;

public class MySqlSyncWatermarkRepository implements SyncWatermarkRepository {

    private final DataSource ds;

    public MySqlSyncWatermarkRepository(DataSource ds) {
        this.ds = ds;
    }

    @Override
    public Optional<SyncWatermark> findBySourceId(UUID sourceId) {
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "SELECT id, source_id, last_synced_at FROM sync_watermarks WHERE source_id = ?")) {
            ps.setString(1, sourceId.toString());
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return Optional.empty();
                return Optional.of(new SyncWatermark(
                        UUID.fromString(rs.getString("id")),
                        UUID.fromString(rs.getString("source_id")),
                        rs.getTimestamp("last_synced_at").toInstant()));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to find sync watermark", e);
        }
    }

    @Override
    public void save(SyncWatermark watermark) {
        String sql = "INSERT INTO sync_watermarks (id, source_id, last_synced_at) " +
                     "VALUES (?, ?, ?) " +
                     "ON DUPLICATE KEY UPDATE last_synced_at = VALUES(last_synced_at)";
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, watermark.getId().toString());
            ps.setString(2, watermark.getSourceId().toString());
            ps.setTimestamp(3, Timestamp.from(watermark.getLastSyncedAt()));
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to save sync watermark", e);
        }
    }
}
