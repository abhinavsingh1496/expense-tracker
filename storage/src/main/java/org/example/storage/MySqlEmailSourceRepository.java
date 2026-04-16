package org.example.storage;

import org.example.core.domain.EmailSource;
import org.example.core.repository.EmailSourceRepository;

import javax.sql.DataSource;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class MySqlEmailSourceRepository implements EmailSourceRepository {

    private final DataSource ds;

    public MySqlEmailSourceRepository(DataSource ds) {
        this.ds = ds;
    }

    @Override
    public List<EmailSource> findAll() {
        List<EmailSource> results = new ArrayList<>();
        try (Connection c = ds.getConnection();
             Statement s = c.createStatement();
             ResultSet rs = s.executeQuery(
                     "SELECT id, provider, email_address, display_name, config_json FROM email_sources ORDER BY email_address")) {
            while (rs.next()) {
                results.add(mapRow(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to list email sources", e);
        }
        return results;
    }

    @Override
    public void save(EmailSource source) {
        String sql = "INSERT INTO email_sources (id, provider, email_address, display_name, config_json) " +
                     "VALUES (?, ?, ?, ?, ?) " +
                     "ON DUPLICATE KEY UPDATE provider = VALUES(provider), display_name = VALUES(display_name), config_json = VALUES(config_json)";
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, source.getId().toString());
            ps.setString(2, source.getProvider().name());
            ps.setString(3, source.getEmailAddress());
            ps.setString(4, source.getDisplayName());
            ps.setString(5, source.getConfigJson());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to save email source", e);
        }
    }

    @Override
    public Optional<EmailSource> findByEmail(String emailAddress) {
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "SELECT id, provider, email_address, display_name, config_json FROM email_sources WHERE email_address = ?")) {
            ps.setString(1, emailAddress);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return Optional.empty();
                return Optional.of(mapRow(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to find email source by email", e);
        }
    }

    private EmailSource mapRow(ResultSet rs) throws SQLException {
        return new EmailSource(
                java.util.UUID.fromString(rs.getString("id")),
                EmailSource.Provider.valueOf(rs.getString("provider")),
                rs.getString("email_address"),
                rs.getString("display_name"),
                rs.getString("config_json"));
    }
}
