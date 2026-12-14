package org.delcom.ifs25031springbootkantincheck.adapter.repository.jdbc;

import org.delcom.ifs25031springbootkantincheck.domain.entity.AvailabilityStatus;
import org.delcom.ifs25031springbootkantincheck.domain.entity.MenuEntity;
import org.delcom.ifs25031springbootkantincheck.domain.exception.EntityNotFoundException;
import org.delcom.ifs25031springbootkantincheck.domain.repository.MenuRepository;

import javax.sql.DataSource;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcMenuRepository extends JdbcRepository implements MenuRepository {

    private static final String COLUMNS =
            "id, nama_menu, deskripsi, kategori, harga, foto, status_ketersediaan, created_at";

    public JdbcMenuRepository(DataSource dataSource) {
        super(dataSource);
    }

    @Override
    public Optional<MenuEntity> findById(Long id) {
        try (var connection = connection();
             var statement = connection.prepareStatement(
                     "SELECT " + COLUMNS + " FROM menus WHERE id = ?")) {
            statement.setLong(1, id);
            try (var resultSet = statement.executeQuery()) {
                return resultSet.next() ? Optional.of(map(resultSet)) : Optional.empty();
            }
        } catch (SQLException exception) {
            throw databaseError("menus.findById", exception);
        }
    }

    @Override
    public List<MenuEntity> findAll() {
        try (var connection = connection();
             var statement = connection.prepareStatement(
                     "SELECT " + COLUMNS + " FROM menus ORDER BY id");
             var resultSet = statement.executeQuery()) {
            List<MenuEntity> menus = new ArrayList<>();
            while (resultSet.next()) {
                menus.add(map(resultSet));
            }
            return menus;
        } catch (SQLException exception) {
            throw databaseError("menus.findAll", exception);
        }
    }

    @Override
    public MenuEntity save(MenuEntity entity) {
        Instant createdAt = entity.createdAt() == null ? Instant.now() : entity.createdAt();
        try (var connection = connection()) {
            long id = insertAndReturnKey(connection,
                    "INSERT INTO menus (nama_menu, deskripsi, kategori, harga, foto, "
                            + "status_ketersediaan, created_at) VALUES (?, ?, ?, ?, ?, ?, ?)",
                    statement -> {
                        statement.setString(1, entity.namaMenu());
                        statement.setString(2, entity.deskripsi());
                        statement.setString(3, entity.kategori());
                        statement.setInt(4, entity.harga());
                        statement.setString(5, entity.foto());
                        statement.setString(6, entity.statusKetersediaan().name());
                        statement.setTimestamp(7, Timestamp.from(createdAt));
                    });
            return findById(id).orElseThrow(() -> new EntityNotFoundException("Menu", id));
        } catch (SQLException exception) {
            throw databaseError("menus.save", exception);
        }
    }

    @Override
    public MenuEntity update(MenuEntity entity) {
        try (var connection = connection();
             var statement = connection.prepareStatement(
                     "UPDATE menus SET nama_menu = ?, deskripsi = ?, kategori = ?, "
                             + "harga = ?, foto = ?, status_ketersediaan = ? WHERE id = ?")) {
            statement.setString(1, entity.namaMenu());
            statement.setString(2, entity.deskripsi());
            statement.setString(3, entity.kategori());
            statement.setInt(4, entity.harga());
            statement.setString(5, entity.foto());
            statement.setString(6, entity.statusKetersediaan().name());
            statement.setLong(7, entity.id());
            if (statement.executeUpdate() == 0) {
                throw new EntityNotFoundException("Menu", entity.id());
            }
        } catch (SQLException exception) {
            throw databaseError("menus.update", exception);
        }
        return findById(entity.id())
                .orElseThrow(() -> new EntityNotFoundException("Menu", entity.id()));
    }

    @Override
    public void delete(Long id) {
        try (var connection = connection();
             var statement = connection.prepareStatement("DELETE FROM menus WHERE id = ?")) {
            statement.setLong(1, id);
            statement.executeUpdate();
        } catch (SQLException exception) {
            throw databaseError("menus.delete", exception);
        }
    }

    private MenuEntity map(ResultSet resultSet) throws SQLException {
        String status = resultSet.getString("status_ketersediaan");
        return new MenuEntity(
                resultSet.getLong("id"),
                resultSet.getString("nama_menu"),
                resultSet.getString("deskripsi"),
                resultSet.getString("kategori"),
                resultSet.getInt("harga"),
                resultSet.getString("foto"),
                "HABIS".equals(status) ? AvailabilityStatus.HABIS : AvailabilityStatus.TERSEDIA,
                instant(resultSet, "created_at")
        );
    }
}
