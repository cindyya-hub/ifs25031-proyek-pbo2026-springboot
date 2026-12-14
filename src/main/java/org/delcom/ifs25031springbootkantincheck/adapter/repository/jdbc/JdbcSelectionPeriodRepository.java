package org.delcom.ifs25031springbootkantincheck.adapter.repository.jdbc;

import org.delcom.ifs25031springbootkantincheck.domain.entity.PeriodStatus;
import org.delcom.ifs25031springbootkantincheck.domain.entity.SelectionPeriodEntity;
import org.delcom.ifs25031springbootkantincheck.domain.exception.EntityNotFoundException;
import org.delcom.ifs25031springbootkantincheck.domain.repository.SelectionPeriodRepository;

import javax.sql.DataSource;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Optional;

public class JdbcSelectionPeriodRepository extends JdbcRepository
        implements SelectionPeriodRepository {

    private static final String COLUMNS =
            "id, tanggal, waktu_mulai, waktu_selesai, status, updated_at";

    public JdbcSelectionPeriodRepository(DataSource dataSource) {
        super(dataSource);
    }

    @Override
    public Optional<SelectionPeriodEntity> findByDate(String tanggal) {
        try (var connection = connection();
             var statement = connection.prepareStatement(
                     "SELECT " + COLUMNS + " FROM selection_periods "
                             + "WHERE tanggal = ? LIMIT 1")) {
            statement.setString(1, tanggal);
            try (var resultSet = statement.executeQuery()) {
                return resultSet.next() ? Optional.of(map(resultSet)) : Optional.empty();
            }
        } catch (SQLException exception) {
            throw databaseError("selectionPeriods.findByDate", exception);
        }
    }

    @Override
    public SelectionPeriodEntity upsertPeriod(PeriodData data) {
        Instant now = Instant.now();
        Optional<SelectionPeriodEntity> existing = findByDate(data.tanggal());

        try (var connection = connection()) {
            if (existing.isPresent()) {
                try (var statement = connection.prepareStatement(
                        "UPDATE selection_periods SET waktu_mulai = ?, waktu_selesai = ?, "
                                + "status = ?, updated_at = ? WHERE id = ?")) {
                    statement.setString(1, data.waktuMulai());
                    statement.setString(2, data.waktuSelesai());
                    statement.setString(3, data.status().name());
                    statement.setTimestamp(4, Timestamp.from(now));
                    statement.setLong(5, existing.get().id());
                    statement.executeUpdate();
                }
                return findByIdOrThrow(existing.get().id());
            }

            long id = insertAndReturnKey(connection,
                    "INSERT INTO selection_periods "
                            + "(tanggal, waktu_mulai, waktu_selesai, status, updated_at) "
                            + "VALUES (?, ?, ?, ?, ?)",
                    statement -> {
                        statement.setString(1, data.tanggal());
                        statement.setString(2, data.waktuMulai());
                        statement.setString(3, data.waktuSelesai());
                        statement.setString(4, data.status().name());
                        statement.setTimestamp(5, Timestamp.from(now));
                    });
            return findByIdOrThrow(id);
        } catch (SQLException exception) {
            throw databaseError("selectionPeriods.upsertPeriod", exception);
        }
    }

    private SelectionPeriodEntity findByIdOrThrow(long id) {
        try (var connection = connection();
             var statement = connection.prepareStatement(
                     "SELECT " + COLUMNS + " FROM selection_periods WHERE id = ?")) {
            statement.setLong(1, id);
            try (var resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return map(resultSet);
                }
            }
        } catch (SQLException exception) {
            throw databaseError("selectionPeriods.findById", exception);
        }
        throw new EntityNotFoundException("Periode Pemilihan", id);
    }

    private SelectionPeriodEntity map(ResultSet resultSet) throws SQLException {
        String status = resultSet.getString("status");
        return new SelectionPeriodEntity(
                resultSet.getLong("id"),
                resultSet.getString("tanggal"),
                resultSet.getString("waktu_mulai"),
                resultSet.getString("waktu_selesai"),
                "CLOSED".equals(status) ? PeriodStatus.CLOSED : PeriodStatus.OPEN,
                instant(resultSet, "updated_at")
        );
    }
}
