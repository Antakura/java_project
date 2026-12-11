package com.delivery.repository.impl;

import com.delivery.model.AbstractEntity;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public abstract class AbstractSqliteRepository<T extends AbstractEntity> {

    @FunctionalInterface
    protected interface RowMapper<R> {
        R map(ResultSet rs) throws SQLException;
    }

    @FunctionalInterface
    protected interface SqlBinder {
        void bind(PreparedStatement ps) throws SQLException;
    }

    @FunctionalInterface
    protected interface SqlWork {
        void run() throws SQLException;
    }

    protected final Connection connection;
    private final String entityLabel;

    protected AbstractSqliteRepository(Connection connection, String entityLabel) {
        this.connection = connection;
        this.entityLabel = entityLabel;
    }

    protected abstract String table();

    protected abstract String insertColumns();

    protected abstract void bindFields(PreparedStatement ps, T entity, int offset) throws SQLException;

    protected abstract T readRow(ResultSet rs) throws SQLException;

    public void save(T entity) {
        String columns = insertColumns();
        int columnCount = countColumns(columns);
        String error = "Error saving " + entityLabel;
        if (entity.getId() == 0) {
            String sql = "INSERT INTO " + table() + " (" + columns + ") VALUES ("
                    + placeholders(columnCount) + ")";
            entity.assignId(insertReturningKey(sql, ps -> bindFields(ps, entity, 1), error));
        } else {
            String sql = "INSERT OR REPLACE INTO " + table() + " (id, " + columns + ") VALUES ("
                    + placeholders(columnCount + 1) + ")";
            update(sql, ps -> {
                ps.setLong(1, entity.getId());
                bindFields(ps, entity, 2);
            }, error);
        }
    }

    public Optional<T> findById(long id) {
        return queryOne("SELECT * FROM " + table() + " WHERE id = ?",
                ps -> ps.setLong(1, id), this::readRow, "Error finding " + entityLabel);
    }

    public List<T> findAll() {
        return queryList("SELECT * FROM " + table() + " ORDER BY id",
                ps -> { }, this::readRow, "Error finding all " + entityLabel + "s");
    }

    public void delete(long id) {
        update("DELETE FROM " + table() + " WHERE id = ?",
                ps -> ps.setLong(1, id), "Error deleting " + entityLabel);
    }

    protected <R> Optional<R> queryOne(String sql, SqlBinder binder, RowMapper<R> mapper, String error) {
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            binder.bind(ps);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapper.map(rs));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException(error, e);
        }
        return Optional.empty();
    }

    protected <R> List<R> queryList(String sql, SqlBinder binder, RowMapper<R> mapper, String error) {
        List<R> result = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            binder.bind(ps);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(mapper.map(rs));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException(error, e);
        }
        return result;
    }

    protected void update(String sql, SqlBinder binder, String error) {
        try {
            executeUpdate(sql, binder);
        } catch (SQLException e) {
            throw new RuntimeException(error, e);
        }
    }

    protected long insertReturningKey(String sql, SqlBinder binder, String error) {
        try {
            return executeInsert(sql, binder);
        } catch (SQLException e) {
            throw new RuntimeException(error, e);
        }
    }

    protected void executeUpdate(String sql, SqlBinder binder) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            binder.bind(ps);
            ps.executeUpdate();
        }
    }

    protected long executeInsert(String sql, SqlBinder binder) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            binder.bind(ps);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("No generated key for a new " + entityLabel);
                }
                return keys.getLong(1);
            }
        }
    }

    protected void inTransaction(String error, SqlWork work) {
        synchronized (connection) {
            try {
                connection.setAutoCommit(false);
                work.run();
                connection.commit();
            } catch (SQLException e) {
                rollback();
                throw new RuntimeException(error, e);
            } catch (RuntimeException e) {
                rollback();
                throw e;
            } finally {
                restoreAutoCommit();
            }
        }
    }

    protected static Long nullableLong(ResultSet rs, String column) throws SQLException {
        long value = rs.getLong(column);
        return rs.wasNull() ? null : value;
    }

    private void rollback() {
        try {
            connection.rollback();
        } catch (SQLException ex) {
            throw new RuntimeException("Error rolling back transaction", ex);
        }
    }

    private void restoreAutoCommit() {
        try {
            connection.setAutoCommit(true);
        } catch (SQLException e) {
            throw new RuntimeException("Error resetting auto-commit", e);
        }
    }

    private static int countColumns(String columns) {
        return columns.split(",").length;
    }

    private static String placeholders(int count) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < count; i++) {
            if (i > 0) {
                sb.append(", ");
            }
            sb.append('?');
        }
        return sb.toString();
    }
}
