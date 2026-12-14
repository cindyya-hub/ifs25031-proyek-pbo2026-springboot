package org.delcom.ifs25031springbootkantincheck.adapter.repository.jdbc;

import org.delcom.ifs25031springbootkantincheck.domain.entity.MenuSelectionEntity;
import org.delcom.ifs25031springbootkantincheck.domain.entity.SelectionRecordDetail;
import org.delcom.ifs25031springbootkantincheck.domain.exception.EntityNotFoundException;
import org.delcom.ifs25031springbootkantincheck.domain.repository.MenuSelectionRepository;

import javax.sql.DataSource;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.StringJoiner;

public class JdbcMenuSelectionRepository extends JdbcRepository
        implements MenuSelectionRepository {
    private static final String SELECT_PREFIX = "SELECT ";
    private static final String COL_TANGGAL = "tanggal";

    private static final String SELECTION_COLUMNS =
            "id, student_id, daily_menu_id, tanggal, status, created_at, updated_at";

    private static final String DETAIL_SELECT = """
            SELECT ms.id AS id, s.id AS student_id, s.nim AS nim, s.nama AS student_name,
                   s.prodi AS prodi, dm.id AS daily_menu_id, m.id AS menu_id,
                   m.nama_menu AS nama_menu, m.harga AS harga, m.foto AS foto,
                   ms.tanggal AS tanggal, ms.status AS status,
                   ms.created_at AS created_at, ms.updated_at AS updated_at
            FROM menu_selections ms
            INNER JOIN students s ON ms.student_id = s.id
            INNER JOIN daily_menus dm ON ms.daily_menu_id = dm.id
            INNER JOIN menus m ON dm.menu_id = m.id
            """;

    public JdbcMenuSelectionRepository(DataSource dataSource) {
        super(dataSource);
    }

    @Override
    public Optional<MenuSelectionEntity> findById(Long id) {
        try (var connection = connection();
             var statement = connection.prepareStatement(
                     SELECT_PREFIX + SELECTION_COLUMNS + " FROM menu_selections WHERE id = ?")) {
            statement.setLong(1, id);
            try (var resultSet = statement.executeQuery()) {
                return resultSet.next() ? Optional.of(mapSelection(resultSet)) : Optional.empty();
            }
        } catch (SQLException exception) {
            throw databaseError("menuSelections.findById", exception);
        }
    }

    @Override
    public List<MenuSelectionEntity> findAll() {
        try (var connection = connection();
             var statement = connection.prepareStatement(
                     SELECT_PREFIX + SELECTION_COLUMNS + " FROM menu_selections "
                             + "ORDER BY updated_at DESC");
             var resultSet = statement.executeQuery()) {
            List<MenuSelectionEntity> items = new ArrayList<>();
            while (resultSet.next()) {
                items.add(mapSelection(resultSet));
            }
            return items;
        } catch (SQLException exception) {
            throw databaseError("menuSelections.findAll", exception);
        }
    }

    @Override
    public Optional<MenuSelectionEntity> findByStudentAndDate(long studentId, String tanggal) {
        try (var connection = connection();
             var statement = connection.prepareStatement(
                     SELECT_PREFIX + SELECTION_COLUMNS + " FROM menu_selections "
                             + "WHERE student_id = ? AND tanggal = ? LIMIT 1")) {
            statement.setLong(1, studentId);
            statement.setString(2, tanggal);
            try (var resultSet = statement.executeQuery()) {
                return resultSet.next() ? Optional.of(mapSelection(resultSet)) : Optional.empty();
            }
        } catch (SQLException exception) {
            throw databaseError("menuSelections.findByStudentAndDate", exception);
        }
    }

    @Override
    public MenuSelectionEntity upsertSelection(SelectionData data) {
        Instant now = Instant.now();
        Optional<MenuSelectionEntity> existing =
                findByStudentAndDate(data.studentId(), data.tanggal());

        try (var connection = connection()) {
            if (existing.isPresent()) {
                try (var statement = connection.prepareStatement(
                        "UPDATE menu_selections SET daily_menu_id = ?, status = ?, "
                                + "updated_at = ? WHERE id = ?")) {
                    statement.setLong(1, data.dailyMenuId());
                    statement.setString(2, "TERKONFIRMASI");
                    statement.setTimestamp(3, Timestamp.from(now));
                    statement.setLong(4, existing.get().id());
                    statement.executeUpdate();
                }
                return findByIdOrThrow(existing.get().id());
            }

            long id = insertAndReturnKey(connection,
                    "INSERT INTO menu_selections "
                            + "(student_id, daily_menu_id, tanggal, status, created_at, updated_at) "
                            + "VALUES (?, ?, ?, ?, ?, ?)",
                    statement -> {
                        statement.setLong(1, data.studentId());
                        statement.setLong(2, data.dailyMenuId());
                        statement.setString(3, data.tanggal());
                        statement.setString(4, "TERKONFIRMASI");
                        statement.setTimestamp(5, Timestamp.from(now));
                        statement.setTimestamp(6, Timestamp.from(now));
                    });
            return findByIdOrThrow(id);
        } catch (SQLException exception) {
            throw databaseError("menuSelections.upsertSelection", exception);
        }
    }

    @Override
    public List<SelectionRecordDetail> findDetailsByDate(String tanggal) {
        return findDetailsRange(new HistoryFilter(tanggal, tanggal, null, null));
    }

    @Override
    public List<SelectionRecordDetail> findDetailsByStudent(long studentId) {
        try (var connection = connection();
             var statement = connection.prepareStatement(
                     DETAIL_SELECT + " WHERE ms.student_id = ? "
                             + "ORDER BY ms.tanggal DESC, ms.updated_at DESC")) {
            statement.setLong(1, studentId);
            try (var resultSet = statement.executeQuery()) {
                List<SelectionRecordDetail> items = new ArrayList<>();
                while (resultSet.next()) {
                    items.add(mapDetail(resultSet));
                }
                return items;
            }
        } catch (SQLException exception) {
            throw databaseError("menuSelections.findDetailsByStudent", exception);
        }
    }

    @Override
    public List<SelectionRecordDetail> findDetailsRange(HistoryFilter filter) {
        StringBuilder sql = new StringBuilder(DETAIL_SELECT);
        List<Object> parameters = new ArrayList<>();
        StringJoiner conditions = new StringJoiner(" AND ");

        if (filter.startDate() != null && !filter.startDate().isBlank()) {
            conditions.add("ms.tanggal >= ?");
            parameters.add(filter.startDate());
        }
        if (filter.endDate() != null && !filter.endDate().isBlank()) {
            conditions.add("ms.tanggal <= ?");
            parameters.add(filter.endDate());
        }
        if (filter.menuId() != null) {
            conditions.add("m.id = ?");
            parameters.add(filter.menuId());
        }
        if (!conditions.toString().isEmpty()) {
            sql.append(" WHERE ").append(conditions);
        }
        sql.append(" ORDER BY ms.tanggal DESC, ms.updated_at DESC");

        try (var connection = connection();
             var statement = connection.prepareStatement(sql.toString())) {
            for (int index = 0; index < parameters.size(); index++) {
                statement.setObject(index + 1, parameters.get(index));
            }
            try (var resultSet = statement.executeQuery()) {
                List<SelectionRecordDetail> items = new ArrayList<>();
                while (resultSet.next()) {
                    items.add(mapDetail(resultSet));
                }

                String query = filter.search() == null
                        ? ""
                        : filter.search().trim().toLowerCase(Locale.ROOT);
                if (query.isEmpty()) {
                    return items;
                }
                return items.stream()
                        .filter(item -> item.studentName().toLowerCase(Locale.ROOT).contains(query)
                                || item.nim().toLowerCase(Locale.ROOT).contains(query)
                                || item.namaMenu().toLowerCase(Locale.ROOT).contains(query))
                        .toList();
            }
        } catch (SQLException exception) {
            throw databaseError("menuSelections.findDetailsRange", exception);
        }
    }

    @Override
    public long countByDate(String tanggal) {
        try (var connection = connection();
             var statement = connection.prepareStatement(
                     "SELECT COUNT(*) FROM menu_selections WHERE tanggal = ?")) {
            statement.setString(1, tanggal);
            try (var resultSet = statement.executeQuery()) {
                return resultSet.next() ? resultSet.getLong(1) : 0;
            }
        } catch (SQLException exception) {
            throw databaseError("menuSelections.countByDate", exception);
        }
    }

    @Override
    public List<DailyMenuCount> getDailyCountsInRange(String startDate, String endDate) {
        String sql = """
                SELECT ms.tanggal AS tanggal, m.id AS menu_id, m.nama_menu AS nama_menu,
                       COUNT(ms.id) AS total
                FROM menu_selections ms
                INNER JOIN daily_menus dm ON ms.daily_menu_id = dm.id
                INNER JOIN menus m ON dm.menu_id = m.id
                WHERE ms.tanggal >= ? AND ms.tanggal <= ?
                GROUP BY ms.tanggal, m.id, m.nama_menu
                """;

        try (var connection = connection();
             var statement = connection.prepareStatement(sql)) {
            statement.setString(1, startDate);
            statement.setString(2, endDate);
            try (var resultSet = statement.executeQuery()) {
                List<DailyMenuCount> items = new ArrayList<>();
                while (resultSet.next()) {
                    items.add(new DailyMenuCount(
                            resultSet.getString(COL_TANGGAL),
                            resultSet.getLong("menu_id"),
                            resultSet.getString("nama_menu"),
                            resultSet.getInt("total")
                    ));
                }
                return items;
            }
        } catch (SQLException exception) {
            throw databaseError("menuSelections.getDailyCountsInRange", exception);
        }
    }

    @Override
    public MenuSelectionEntity save(MenuSelectionEntity entity) {
        return upsertSelection(new SelectionData(
                entity.studentId(), entity.dailyMenuId(), entity.tanggal()));
    }

    @Override
    public MenuSelectionEntity update(MenuSelectionEntity entity) {
        try (var connection = connection();
             var statement = connection.prepareStatement(
                     "UPDATE menu_selections SET daily_menu_id = ?, status = ?, "
                             + "updated_at = ? WHERE id = ?")) {
            statement.setLong(1, entity.dailyMenuId());
            statement.setString(2, entity.status());
            statement.setTimestamp(3, Timestamp.from(Instant.now()));
            statement.setLong(4, entity.id());
            if (statement.executeUpdate() == 0) {
                throw new EntityNotFoundException("MenuSelection", entity.id());
            }
        } catch (SQLException exception) {
            throw databaseError("menuSelections.update", exception);
        }
        return findByIdOrThrow(entity.id());
    }

    @Override
    public void delete(Long id) {
        try (var connection = connection();
             var statement = connection.prepareStatement(
                     "DELETE FROM menu_selections WHERE id = ?")) {
            statement.setLong(1, id);
            statement.executeUpdate();
        } catch (SQLException exception) {
            throw databaseError("menuSelections.delete", exception);
        }
    }

    private MenuSelectionEntity findByIdOrThrow(long id) {
        return findById(id)
                .orElseThrow(() -> new EntityNotFoundException("MenuSelection", id));
    }

    private MenuSelectionEntity mapSelection(ResultSet resultSet) throws SQLException {
        return new MenuSelectionEntity(
                resultSet.getLong("id"),
                resultSet.getLong("student_id"),
                resultSet.getLong("daily_menu_id"),
                resultSet.getString(COL_TANGGAL),
                resultSet.getString("status"),
                instant(resultSet, "created_at"),
                instant(resultSet, "updated_at")
        );
    }

    private SelectionRecordDetail mapDetail(ResultSet resultSet) throws SQLException {
        return new SelectionRecordDetail(
                resultSet.getLong("id"),
                resultSet.getLong("student_id"),
                resultSet.getString("nim"),
                resultSet.getString("student_name"),
                resultSet.getString("prodi"),
                resultSet.getLong("daily_menu_id"),
                resultSet.getLong("menu_id"),
                resultSet.getString("nama_menu"),
                resultSet.getInt("harga"),
                resultSet.getString("foto"),
                resultSet.getString(COL_TANGGAL),
                resultSet.getString("status"),
                instant(resultSet, "created_at"),
                instant(resultSet, "updated_at")
        );
    }
}
