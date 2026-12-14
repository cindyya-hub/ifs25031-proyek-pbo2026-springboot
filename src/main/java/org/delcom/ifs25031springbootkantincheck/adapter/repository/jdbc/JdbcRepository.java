package org.delcom.ifs25031springbootkantincheck.adapter.repository.jdbc;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.Instant;

/**
 * Helper JDBC murni (PreparedStatement), tanpa ORM.
 */
abstract class JdbcRepository {

    private static final Logger LOG = LoggerFactory.getLogger(JdbcRepository.class);

    protected final DataSource dataSource;

    protected JdbcRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    protected Connection connection() throws SQLException {
        return dataSource.getConnection();
    }

    protected long insertAndReturnKey(Connection connection, String sql, SqlBinder binder)
            throws SQLException {
        try (var statement = connection.prepareStatement(
                sql, Statement.RETURN_GENERATED_KEYS)) {
            binder.bind(statement);
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getLong(1);
                }
            }
        }
        throw new SQLException("Gagal memperoleh ID baru dari database.");
    }

    protected static Instant instant(ResultSet resultSet, String column) throws SQLException {
        Timestamp value = resultSet.getTimestamp(column);
        return value == null ? null : value.toInstant();
    }

    protected static Timestamp timestamp(Instant value) {
        return value == null ? null : Timestamp.from(value);
    }

    protected static RuntimeException databaseError(String context, SQLException exception) {
        LOG.error("Database error ({})", context, exception);
        return new IllegalStateException(
                "Operasi database gagal. Silakan coba lagi beberapa saat.", exception);
    }

    @FunctionalInterface
    protected interface SqlBinder {
        void bind(java.sql.PreparedStatement statement) throws SQLException;
    }
}
