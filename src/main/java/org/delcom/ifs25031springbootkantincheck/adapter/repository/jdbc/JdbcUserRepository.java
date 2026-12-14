package org.delcom.ifs25031springbootkantincheck.adapter.repository.jdbc;

import org.delcom.ifs25031springbootkantincheck.domain.entity.UserEntity;
import org.delcom.ifs25031springbootkantincheck.domain.entity.UserRole;
import org.delcom.ifs25031springbootkantincheck.domain.exception.EntityNotFoundException;
import org.delcom.ifs25031springbootkantincheck.domain.repository.UserRepository;

import javax.sql.DataSource;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcUserRepository extends JdbcRepository implements UserRepository {
    private static final String SELECT_PREFIX = "SELECT ";

    private static final String COLUMNS =
            "id, uid, nama, username, email, password_hash, role, created_at";

    public JdbcUserRepository(DataSource dataSource) {
        super(dataSource);
    }

    @Override
    public Optional<UserEntity> findById(Long id) {
        return findOne(SELECT_PREFIX + COLUMNS + " FROM users WHERE id = ?", id);
    }

    @Override
    public List<UserEntity> findAll() {
        try (var connection = connection();
             var statement = connection.prepareStatement(
                     SELECT_PREFIX + COLUMNS + " FROM users ORDER BY id");
             var resultSet = statement.executeQuery()) {
            List<UserEntity> users = new ArrayList<>();
            while (resultSet.next()) {
                users.add(map(resultSet));
            }
            return users;
        } catch (SQLException exception) {
            throw databaseError("users.findAll", exception);
        }
    }

    @Override
    public Optional<UserEntity> findByEmailOrUsername(String identifier) {
        String normalized = identifier == null ? "" : identifier.trim().toLowerCase();
        return findOne(
                SELECT_PREFIX + COLUMNS + " FROM users "
                        + "WHERE LOWER(email) = ? OR LOWER(username) = ? LIMIT 1",
                normalized, normalized);
    }

    @Override
    public Optional<UserEntity> findByUid(String uid) {
        return findOne(SELECT_PREFIX + COLUMNS + " FROM users WHERE uid = ? LIMIT 1", uid);
    }

    @Override
    public long countByRole(UserRole role) {
        try (var connection = connection();
             var statement = connection.prepareStatement(
                     "SELECT COUNT(*) FROM users WHERE role = ?")) {
            statement.setString(1, role.name());
            try (var resultSet = statement.executeQuery()) {
                return resultSet.next() ? resultSet.getLong(1) : 0;
            }
        } catch (SQLException exception) {
            throw databaseError("users.countByRole", exception);
        }
    }

    @Override
    public UserEntity save(UserEntity entity) {
        Instant createdAt = entity.createdAt() == null ? Instant.now() : entity.createdAt();
        try (var connection = connection()) {
            long id = insertAndReturnKey(connection,
                    "INSERT INTO users "
                            + "(uid, nama, username, email, password_hash, role, created_at) "
                            + "VALUES (?, ?, ?, ?, ?, ?, ?)",
                    statement -> {
                        statement.setString(1, entity.uid());
                        statement.setString(2, entity.nama());
                        statement.setString(3, entity.username());
                        statement.setString(4, entity.email());
                        statement.setString(5, entity.passwordHash());
                        statement.setString(6, entity.role().name());
                        statement.setTimestamp(7, Timestamp.from(createdAt));
                    });
            return findById(id).orElseThrow(() -> new EntityNotFoundException("User", id));
        } catch (SQLException exception) {
            throw databaseError("users.save", exception);
        }
    }

    @Override
    public UserEntity upsertGoogleUser(GoogleUserData data) {
        Optional<UserEntity> existingByEmail = findByEmailOrUsername(data.email());
        if (existingByEmail.isPresent()) {
            UserEntity existing = existingByEmail.get();
            String nama = existing.nama() == null || existing.nama().isBlank()
                    ? data.nama()
                    : existing.nama();
            return update(new UserEntity(
                    existing.id(),
                    data.uid(),
                    nama,
                    existing.username(),
                    existing.email(),
                    existing.passwordHash(),
                    existing.role(),
                    existing.createdAt()
            ));
        }

        Optional<UserEntity> existingByUid = findByUid(data.uid());
        if (existingByUid.isPresent()) {
            UserEntity existing = existingByUid.get();
            return update(new UserEntity(
                    existing.id(),
                    data.uid(),
                    data.nama(),
                    existing.username(),
                    data.email(),
                    existing.passwordHash(),
                    existing.role(),
                    existing.createdAt()
            ));
        }

        return save(new UserEntity(
                0,
                data.uid(),
                data.nama(),
                data.username(),
                data.email(),
                null,
                data.role(),
                null
        ));
    }

    @Override
    public UserEntity update(UserEntity entity) {
        try (var connection = connection();
             var statement = connection.prepareStatement(
                     "UPDATE users SET nama = ?, username = ?, email = ?, "
                             + "password_hash = ?, role = ?, uid = ? WHERE id = ?")) {
            statement.setString(1, entity.nama());
            statement.setString(2, entity.username());
            statement.setString(3, entity.email());
            statement.setString(4, entity.passwordHash());
            statement.setString(5, entity.role().name());
            statement.setString(6, entity.uid());
            statement.setLong(7, entity.id());
            if (statement.executeUpdate() == 0) {
                throw new EntityNotFoundException("User", entity.id());
            }
        } catch (SQLException exception) {
            throw databaseError("users.update", exception);
        }
        return findById(entity.id())
                .orElseThrow(() -> new EntityNotFoundException("User", entity.id()));
    }

    @Override
    public void delete(Long id) {
        try (var connection = connection();
             var statement = connection.prepareStatement("DELETE FROM users WHERE id = ?")) {
            statement.setLong(1, id);
            statement.executeUpdate();
        } catch (SQLException exception) {
            throw databaseError("users.delete", exception);
        }
    }

    private Optional<UserEntity> findOne(String sql, Object... parameters) {
        try (var connection = connection();
             var statement = connection.prepareStatement(sql)) {
            for (int index = 0; index < parameters.length; index++) {
                statement.setObject(index + 1, parameters[index]);
            }
            try (var resultSet = statement.executeQuery()) {
                return resultSet.next() ? Optional.of(map(resultSet)) : Optional.empty();
            }
        } catch (SQLException exception) {
            throw databaseError("users.findOne", exception);
        }
    }

    private UserEntity map(ResultSet resultSet) throws SQLException {
        String role = resultSet.getString("role");
        return new UserEntity(
                resultSet.getLong("id"),
                resultSet.getString("uid"),
                resultSet.getString("nama"),
                resultSet.getString("username"),
                resultSet.getString("email"),
                resultSet.getString("password_hash"),
                "ADMIN".equals(role) ? UserRole.ADMIN : UserRole.STUDENT,
                instant(resultSet, "created_at")
        );
    }
}
