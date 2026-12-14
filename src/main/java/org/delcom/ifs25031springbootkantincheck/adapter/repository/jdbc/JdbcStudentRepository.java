package org.delcom.ifs25031springbootkantincheck.adapter.repository.jdbc;

import org.delcom.ifs25031springbootkantincheck.domain.entity.StudentEntity;
import org.delcom.ifs25031springbootkantincheck.domain.exception.EntityNotFoundException;
import org.delcom.ifs25031springbootkantincheck.domain.repository.StudentRepository;

import javax.sql.DataSource;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcStudentRepository extends JdbcRepository implements StudentRepository {
    private static final String SELECT_PREFIX = "SELECT ";

    private static final String COLUMNS = "id, user_id, nim, nama, prodi, created_at";

    public JdbcStudentRepository(DataSource dataSource) {
        super(dataSource);
    }

    @Override
    public Optional<StudentEntity> findById(Long id) {
        return findOne(SELECT_PREFIX + COLUMNS + " FROM students WHERE id = ?", id);
    }

    @Override
    public List<StudentEntity> findAll() {
        try (var connection = connection();
             var statement = connection.prepareStatement(
                     SELECT_PREFIX + COLUMNS + " FROM students ORDER BY nim");
             var resultSet = statement.executeQuery()) {
            List<StudentEntity> students = new ArrayList<>();
            while (resultSet.next()) {
                students.add(map(resultSet));
            }
            return students;
        } catch (SQLException exception) {
            throw databaseError("students.findAll", exception);
        }
    }

    @Override
    public Optional<StudentEntity> findByUserId(long userId) {
        return findOne(SELECT_PREFIX + COLUMNS + " FROM students WHERE user_id = ? LIMIT 1",
                userId);
    }

    @Override
    public Optional<StudentEntity> findByNim(String nim) {
        return findOne(SELECT_PREFIX + COLUMNS + " FROM students WHERE nim = ? LIMIT 1",
                nim == null ? "" : nim.trim().toUpperCase());
    }

    @Override
    public long countAll() {
        try (var connection = connection();
             var statement = connection.prepareStatement("SELECT COUNT(*) FROM students");
             var resultSet = statement.executeQuery()) {
            return resultSet.next() ? resultSet.getLong(1) : 0;
        } catch (SQLException exception) {
            throw databaseError("students.countAll", exception);
        }
    }

    @Override
    public StudentEntity save(StudentEntity entity) {
        Instant createdAt = entity.createdAt() == null ? Instant.now() : entity.createdAt();
        try (var connection = connection()) {
            long id = insertAndReturnKey(connection,
                    "INSERT INTO students (user_id, nim, nama, prodi, created_at) "
                            + "VALUES (?, ?, ?, ?, ?)",
                    statement -> {
                        statement.setLong(1, entity.userId());
                        statement.setString(2, entity.nim());
                        statement.setString(3, entity.nama());
                        statement.setString(4, entity.prodi());
                        statement.setTimestamp(5, Timestamp.from(createdAt));
                    });
            return findById(id).orElseThrow(() -> new EntityNotFoundException("Student", id));
        } catch (SQLException exception) {
            throw databaseError("students.save", exception);
        }
    }

    @Override
    public StudentEntity update(StudentEntity entity) {
        try (var connection = connection();
             var statement = connection.prepareStatement(
                     "UPDATE students SET nim = ?, nama = ?, prodi = ? WHERE id = ?")) {
            statement.setString(1, entity.nim());
            statement.setString(2, entity.nama());
            statement.setString(3, entity.prodi());
            statement.setLong(4, entity.id());
            if (statement.executeUpdate() == 0) {
                throw new EntityNotFoundException("Student", entity.id());
            }
        } catch (SQLException exception) {
            throw databaseError("students.update", exception);
        }
        return findById(entity.id())
                .orElseThrow(() -> new EntityNotFoundException("Student", entity.id()));
    }

    @Override
    public void delete(Long id) {
        try (var connection = connection();
             var statement = connection.prepareStatement("DELETE FROM students WHERE id = ?")) {
            statement.setLong(1, id);
            statement.executeUpdate();
        } catch (SQLException exception) {
            throw databaseError("students.delete", exception);
        }
    }

    private Optional<StudentEntity> findOne(String sql, Object... parameters) {
        try (var connection = connection();
             var statement = connection.prepareStatement(sql)) {
            for (int index = 0; index < parameters.length; index++) {
                statement.setObject(index + 1, parameters[index]);
            }
            try (var resultSet = statement.executeQuery()) {
                return resultSet.next() ? Optional.of(map(resultSet)) : Optional.empty();
            }
        } catch (SQLException exception) {
            throw databaseError("students.findOne", exception);
        }
    }

    private StudentEntity map(ResultSet resultSet) throws SQLException {
        return new StudentEntity(
                resultSet.getLong("id"),
                resultSet.getLong("user_id"),
                resultSet.getString("nim"),
                resultSet.getString("nama"),
                resultSet.getString("prodi"),
                instant(resultSet, "created_at")
        );
    }
}
