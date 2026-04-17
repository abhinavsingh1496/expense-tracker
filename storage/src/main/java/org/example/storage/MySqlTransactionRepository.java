package org.example.storage;

import org.example.core.domain.Category;
import org.example.core.domain.EmailSource;
import org.example.core.domain.Transaction;
import org.example.core.domain.TransactionFilter;
import org.example.core.repository.TransactionRepository;

import javax.sql.DataSource;
import java.sql.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class MySqlTransactionRepository implements TransactionRepository {

    private final DataSource ds;

    public MySqlTransactionRepository(DataSource ds) {
        this.ds = ds;
    }

    @Override
    public void saveAll(List<Transaction> transactions) {
        String sql = "INSERT INTO transactions(" +
                "id, message_id, email_source_id, amount, currency, type, account_type, " +
                "merchant, description, transacted_at, category_id, sub_category, raw_email_subject, created_at" +
                ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            for (Transaction tx : transactions) {
                if (existsByMessageId(tx.getMessageId())) continue;
                ps.setString(1, tx.getId().toString());
                ps.setString(2, tx.getMessageId());
                ps.setString(3, tx.getEmailSource() != null ? tx.getEmailSource().getId().toString() : null);
                ps.setBigDecimal(4, tx.getAmount());
                ps.setString(5, tx.getCurrency() != null ? tx.getCurrency() : "INR");
                ps.setString(6, tx.getType().name());
                ps.setString(7, tx.getAccountType().name());
                ps.setString(8, tx.getMerchant());
                ps.setString(9, tx.getDescription());
                ps.setTimestamp(10, Timestamp.from(tx.getTransactedAt()));
                ps.setString(11, tx.getCategory() != null ? tx.getCategory().getId().toString() : null);
                ps.setString(12, tx.getSubCategory());
                ps.setString(13, tx.getRawEmailSubject());
                ps.setTimestamp(14, Timestamp.from(tx.getCreatedAt() != null ? tx.getCreatedAt() : Instant.now()));
                ps.addBatch();
            }
            ps.executeBatch();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to save transactions", e);
        }
    }

    @Override
    public boolean existsByMessageId(String messageId) {
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "SELECT 1 FROM transactions WHERE message_id = ? LIMIT 1")) {
            ps.setString(1, messageId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to check message existence", e);
        }
    }

    @Override
    public List<Transaction> findByDateRange(Instant from, Instant to, TransactionFilter filter) {
        StringBuilder sql = new StringBuilder(
                "SELECT t.id, t.message_id, t.email_source_id, t.amount, t.currency, t.type, t.account_type, " +
                        "t.merchant, t.description, t.transacted_at, t.sub_category, t.raw_email_subject, t.created_at, " +
                        "c.id AS cat_id, c.name AS cat_name, c.is_system " +
                        "FROM transactions t " +
                        "LEFT JOIN categories c ON t.category_id = c.id " +
                        "WHERE t.transacted_at >= ? AND t.transacted_at < ?");

        if (filter.type() != null) sql.append(" AND t.type = ?");
        if (filter.accountType() != null) sql.append(" AND t.account_type = ?");
        if (filter.categoryId() != null) sql.append(" AND t.category_id = ?");

        sql.append(" ORDER BY t.transacted_at DESC");

        List<Transaction> results = new ArrayList<>();
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(sql.toString())) {
            int idx = 1;
            ps.setTimestamp(idx++, Timestamp.from(from));
            ps.setTimestamp(idx++, Timestamp.from(to));
            if (filter.type() != null) ps.setString(idx++, filter.type().name());
            if (filter.accountType() != null) ps.setString(idx++, filter.accountType().name());
            if (filter.categoryId() != null) ps.setString(idx, filter.categoryId());

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    results.add(mapRow(rs));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to query transactions", e);
        }
        return results;
    }

    @Override
    public void updateCategory(UUID id, UUID categoryId, String subCategory) {
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "UPDATE transactions SET category_id = ?, sub_category = ? WHERE id = ?")) {
            ps.setString(1, categoryId != null ? categoryId.toString() : null);
            ps.setString(2, subCategory);
            ps.setString(3, id.toString());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to update category on transaction", e);
        }
    }

    private Transaction mapRow(ResultSet rs) throws SQLException {
        Transaction.Builder b = Transaction.builder()
                .id(UUID.fromString(rs.getString("id")))
                .messageId(rs.getString("message_id"))
                .amount(rs.getBigDecimal("amount"))
                .currency(rs.getString("currency"))
                .type(Transaction.Type.valueOf(rs.getString("type")))
                .accountType(Transaction.AccountType.valueOf(rs.getString("account_type")))
                .merchant(rs.getString("merchant"))
                .description(rs.getString("description"))
                .transactedAt(rs.getTimestamp("transacted_at").toInstant())
                .subCategory(rs.getString("sub_category"))
                .rawEmailSubject(rs.getString("raw_email_subject"))
                .createdAt(rs.getTimestamp("created_at").toInstant());

        // Reconstruct a minimal EmailSource stub from email_source_id (no JOIN needed for basic use)
        String sourceId = rs.getString("email_source_id");
        if (sourceId != null) {
            b.emailSource(new EmailSource(UUID.fromString(sourceId),
                    EmailSource.Provider.GMAIL, "unknown@unknown", null, null));
        }

        String catId = rs.getString("cat_id");
        if (catId != null) {
            b.category(new Category(UUID.fromString(catId),
                    rs.getString("cat_name"),
                    rs.getBoolean("is_system"),
                    List.of()));
        }

        return b.build();
    }
}
