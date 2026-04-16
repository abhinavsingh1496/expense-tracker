package org.example.storage;

import org.example.core.domain.Category;
import org.example.core.domain.CategoryRule;
import org.example.core.repository.CategoryRepository;

import javax.sql.DataSource;
import java.sql.*;
import java.util.*;

public class MySqlCategoryRepository implements CategoryRepository {

    private final DataSource ds;

    public MySqlCategoryRepository(DataSource ds) {
        this.ds = ds;
    }

    @Override
    public List<Category> findAll() {
        Map<UUID, Category> byId = new LinkedHashMap<>();
        try (Connection c = ds.getConnection()) {
            try (Statement s = c.createStatement();
                 ResultSet rs = s.executeQuery("SELECT id, name, is_system FROM categories ORDER BY name")) {
                while (rs.next()) {
                    UUID id = UUID.fromString(rs.getString("id"));
                    byId.put(id, new Category(id, rs.getString("name"), rs.getBoolean("is_system"), new ArrayList<>()));
                }
            }
            try (Statement s = c.createStatement();
                 ResultSet rs = s.executeQuery(
                         "SELECT id, category_id, match_type, pattern, sub_category, priority FROM category_rules")) {
                while (rs.next()) {
                    UUID ruleId = UUID.fromString(rs.getString("id"));
                    UUID catId = UUID.fromString(rs.getString("category_id"));
                    CategoryRule rule = new CategoryRule(
                            ruleId,
                            CategoryRule.MatchType.valueOf(rs.getString("match_type")),
                            rs.getString("pattern"),
                            rs.getString("sub_category"),
                            rs.getInt("priority"));
                    Category cat = byId.get(catId);
                    if (cat != null) cat.addRule(rule);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to load categories", e);
        }
        return new ArrayList<>(byId.values());
    }

    @Override
    public void save(Category category) {
        try (Connection c = ds.getConnection()) {
            c.setAutoCommit(false);
            try {
                upsertCategory(c, category);
                // Delete existing rules then re-insert, to reflect any removals
                try (PreparedStatement ps = c.prepareStatement(
                        "DELETE FROM category_rules WHERE category_id = ?")) {
                    ps.setString(1, category.getId().toString());
                    ps.executeUpdate();
                }
                for (CategoryRule rule : category.getRules()) {
                    insertRule(c, category.getId(), rule);
                }
                c.commit();
            } catch (SQLException e) {
                c.rollback();
                throw e;
            } finally {
                c.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to save category", e);
        }
    }

    private void upsertCategory(Connection c, Category category) throws SQLException {
        // Try MERGE (H2) first, fall back to INSERT OR REPLACE logic
        try (PreparedStatement ps = c.prepareStatement(
                "MERGE INTO categories(id, name, is_system) KEY(id) VALUES (?, ?, ?)")) {
            ps.setString(1, category.getId().toString());
            ps.setString(2, category.getName());
            ps.setBoolean(3, category.isSystem());
            ps.executeUpdate();
        }
    }

    private void insertRule(Connection c, UUID categoryId, CategoryRule rule) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO category_rules(id, category_id, match_type, pattern, sub_category, priority) VALUES (?, ?, ?, ?, ?, ?)")) {
            ps.setString(1, rule.getId().toString());
            ps.setString(2, categoryId.toString());
            ps.setString(3, rule.getMatchType().name());
            ps.setString(4, rule.getPattern());
            ps.setString(5, rule.getSubCategory());
            ps.setInt(6, rule.getPriority());
            ps.executeUpdate();
        }
    }

    /**
     * No-op: rules must be added to a Category via {@link Category#addRule} and then the
     * Category saved via {@link #save(Category)}. This matches the in-memory implementation
     * and avoids the ambiguity of which category owns the rule.
     */
    @Override
    public void saveRule(CategoryRule rule) {
        // no-op — rules are persisted through save(Category)
    }

    @Override
    public Optional<Category> findByName(String name) {
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "SELECT id, name, is_system FROM categories WHERE name = ?")) {
            ps.setString(1, name);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return Optional.empty();
                UUID id = UUID.fromString(rs.getString("id"));
                return Optional.of(new Category(id, rs.getString("name"), rs.getBoolean("is_system"), new ArrayList<>()));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to find category by name", e);
        }
    }
}
