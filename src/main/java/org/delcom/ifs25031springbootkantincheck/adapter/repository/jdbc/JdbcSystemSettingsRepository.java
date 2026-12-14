package org.delcom.ifs25031springbootkantincheck.adapter.repository.jdbc;

import org.delcom.ifs25031springbootkantincheck.domain.repository.SystemSettingsRepository;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

public class JdbcSystemSettingsRepository extends JdbcRepository
        implements SystemSettingsRepository {

    public JdbcSystemSettingsRepository(DataSource dataSource) {
        super(dataSource);
    }

    @Override
    public Map<String, String> getAll() {
        try (var connection = connection();
             var statement = connection.prepareStatement(
                     "SELECT \"key\", \"value\" FROM system_settings ORDER BY \"key\"");
             var resultSet = statement.executeQuery()) {
            Map<String, String> settings = new LinkedHashMap<>();
            while (resultSet.next()) {
                settings.put(resultSet.getString("key"), resultSet.getString("value"));
            }
            return settings;
        } catch (SQLException exception) {
            throw databaseError("systemSettings.getAll", exception);
        }
    }

    @Override
    public Map<String, String> setMany(Map<String, String> entries) {
        try (var connection = connection()) {
            writeInTransaction(connection, entries);
        } catch (SQLException exception) {
            throw databaseError("systemSettings.setMany", exception);
        }
        return getAll();
    }

    private static void writeInTransaction(
            Connection connection,
            Map<String, String> entries
    ) throws SQLException {
        Instant now = Instant.now();
        boolean previousAutoCommit = connection.getAutoCommit();
        connection.setAutoCommit(false);
        try {
            for (Map.Entry<String, String> entry : entries.entrySet()) {
                upsert(connection, entry.getKey(), String.valueOf(entry.getValue()), now);
            }
            connection.commit();
        } catch (SQLException exception) {
            connection.rollback();
            throw exception;
        } finally {
            connection.setAutoCommit(previousAutoCommit);
        }
    }

    private static void upsert(
            Connection connection,
            String key,
            String value,
            Instant now
    ) throws SQLException {
        boolean updated;
        try (var update = connection.prepareStatement(
                "UPDATE system_settings SET \"value\" = ?, updated_at = ? "
                        + "WHERE \"key\" = ?")) {
            update.setString(1, value);
            update.setTimestamp(2, Timestamp.from(now));
            update.setString(3, key);
            updated = update.executeUpdate() > 0;
        }

        if (!updated) {
            try (var insert = connection.prepareStatement(
                    "INSERT INTO system_settings (\"key\", \"value\", updated_at) "
                            + "VALUES (?, ?, ?)")) {
                insert.setString(1, key);
                insert.setString(2, value);
                insert.setTimestamp(3, Timestamp.from(now));
                insert.executeUpdate();
            }
        }
    }
}
