package org.delcom.ifs25031springbootkantincheck.adapter.repository.jdbc;

import org.delcom.ifs25031springbootkantincheck.domain.entity.AvailabilityStatus;
import org.delcom.ifs25031springbootkantincheck.domain.entity.DailyMenuEntity;
import org.delcom.ifs25031springbootkantincheck.domain.entity.DailyMenuStatus;
import org.delcom.ifs25031springbootkantincheck.domain.entity.DailyMenuWithDetails;
import org.delcom.ifs25031springbootkantincheck.domain.exception.EntityNotFoundException;
import org.delcom.ifs25031springbootkantincheck.domain.repository.DailyMenuRepository;

import javax.sql.DataSource;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcDailyMenuRepository extends JdbcRepository implements DailyMenuRepository {

    public JdbcDailyMenuRepository(DataSource dataSource) {
        super(dataSource);
    }

    @Override
    public Optional<DailyMenuEntity> findById(Long id) {
        try (var connection = connection();
             var statement = connection.prepareStatement(
                     "SELECT id, menu_id, tanggal, status FROM daily_menus WHERE id = ?")) {
            statement.setLong(1, id);
            try (var resultSet = statement.executeQuery()) {
                return resultSet.next() ? Optional.of(map(resultSet)) : Optional.empty();
            }
        } catch (SQLException exception) {
            throw databaseError("dailyMenus.findById", exception);
        }
    }

    @Override
    public List<DailyMenuEntity> findAll() {
        try (var connection = connection();
             var statement = connection.prepareStatement(
                     "SELECT id, menu_id, tanggal, status FROM daily_menus ORDER BY id");
             var resultSet = statement.executeQuery()) {
            List<DailyMenuEntity> items = new ArrayList<>();
            while (resultSet.next()) {
                items.add(map(resultSet));
            }
            return items;
        } catch (SQLException exception) {
            throw databaseError("dailyMenus.findAll", exception);
        }
    }

    @Override
    public Optional<DailyMenuEntity> findByMenuAndDate(long menuId, String tanggal) {
        try (var connection = connection();
             var statement = connection.prepareStatement(
                     "SELECT id, menu_id, tanggal, status FROM daily_menus "
                             + "WHERE menu_id = ? AND tanggal = ? LIMIT 1")) {
            statement.setLong(1, menuId);
            statement.setString(2, tanggal);
            try (var resultSet = statement.executeQuery()) {
                return resultSet.next() ? Optional.of(map(resultSet)) : Optional.empty();
            }
        } catch (SQLException exception) {
            throw databaseError("dailyMenus.findByMenuAndDate", exception);
        }
    }

    @Override
    public DailyMenuEntity upsertDailyMenu(
            long menuId,
            String tanggal,
            DailyMenuStatus status
    ) {
        Optional<DailyMenuEntity> existing = findByMenuAndDate(menuId, tanggal);
        if (existing.isPresent()) {
            return update(new DailyMenuEntity(
                    existing.get().id(), menuId, tanggal, status));
        }

        try (var connection = connection()) {
            long id = insertAndReturnKey(connection,
                    "INSERT INTO daily_menus (menu_id, tanggal, status) VALUES (?, ?, ?)",
                    statement -> {
                        statement.setLong(1, menuId);
                        statement.setString(2, tanggal);
                        statement.setString(3, status.name());
                    });
            return findById(id)
                    .orElseThrow(() -> new EntityNotFoundException("DailyMenu", id));
        } catch (SQLException exception) {
            throw databaseError("dailyMenus.upsertDailyMenu", exception);
        }
    }

    @Override
    public List<DailyMenuWithDetails> findByDateWithDetails(String tanggal) {
        String sql = """
                SELECT dm.id AS daily_menu_id, m.id AS menu_id, dm.tanggal,
                       dm.status AS daily_status, m.nama_menu, m.deskripsi, m.kategori,
                       m.harga, m.foto, m.status_ketersediaan,
                       COUNT(ms.id) AS selection_count
                FROM daily_menus dm
                INNER JOIN menus m ON dm.menu_id = m.id
                LEFT JOIN menu_selections ms ON ms.daily_menu_id = dm.id
                WHERE dm.tanggal = ?
                GROUP BY dm.id, m.id, dm.tanggal, dm.status, m.nama_menu, m.deskripsi,
                         m.kategori, m.harga, m.foto, m.status_ketersediaan
                ORDER BY m.id
                """;

        try (var connection = connection();
             var statement = connection.prepareStatement(sql)) {
            statement.setString(1, tanggal);
            try (var resultSet = statement.executeQuery()) {
                List<DailyMenuWithDetails> items = new ArrayList<>();
                while (resultSet.next()) {
                    String dailyStatus = resultSet.getString("daily_status");
                    String availability = resultSet.getString("status_ketersediaan");
                    items.add(new DailyMenuWithDetails(
                            resultSet.getLong("daily_menu_id"),
                            resultSet.getLong("menu_id"),
                            resultSet.getString("tanggal"),
                            "NONAKTIF".equals(dailyStatus)
                                    ? DailyMenuStatus.NONAKTIF
                                    : DailyMenuStatus.AKTIF,
                            resultSet.getString("nama_menu"),
                            resultSet.getString("deskripsi"),
                            resultSet.getString("kategori"),
                            resultSet.getInt("harga"),
                            resultSet.getString("foto"),
                            "HABIS".equals(availability)
                                    ? AvailabilityStatus.HABIS
                                    : AvailabilityStatus.TERSEDIA,
                            resultSet.getInt("selection_count")
                    ));
                }
                return items;
            }
        } catch (SQLException exception) {
            throw databaseError("dailyMenus.findByDateWithDetails", exception);
        }
    }

    @Override
    public DailyMenuEntity save(DailyMenuEntity entity) {
        return upsertDailyMenu(entity.menuId(), entity.tanggal(), entity.status());
    }

    @Override
    public DailyMenuEntity update(DailyMenuEntity entity) {
        try (var connection = connection();
             var statement = connection.prepareStatement(
                     "UPDATE daily_menus SET status = ? WHERE id = ?")) {
            statement.setString(1, entity.status().name());
            statement.setLong(2, entity.id());
            if (statement.executeUpdate() == 0) {
                throw new EntityNotFoundException("DailyMenu", entity.id());
            }
        } catch (SQLException exception) {
            throw databaseError("dailyMenus.update", exception);
        }
        return findById(entity.id())
                .orElseThrow(() -> new EntityNotFoundException("DailyMenu", entity.id()));
    }

    @Override
    public void delete(Long id) {
        try (var connection = connection();
             var statement = connection.prepareStatement(
                     "DELETE FROM daily_menus WHERE id = ?")) {
            statement.setLong(1, id);
            statement.executeUpdate();
        } catch (SQLException exception) {
            throw databaseError("dailyMenus.delete", exception);
        }
    }

    private DailyMenuEntity map(ResultSet resultSet) throws SQLException {
        String status = resultSet.getString("status");
        return new DailyMenuEntity(
                resultSet.getLong("id"),
                resultSet.getLong("menu_id"),
                resultSet.getString("tanggal"),
                "NONAKTIF".equals(status) ? DailyMenuStatus.NONAKTIF : DailyMenuStatus.AKTIF
        );
    }
}
