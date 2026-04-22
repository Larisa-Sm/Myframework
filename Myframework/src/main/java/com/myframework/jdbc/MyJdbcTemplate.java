package com.myframework.jdbc;

import com.myframework.annotations.MyAutowired;
import com.myframework.annotations.MyComponent;
import javax.sql.DataSource;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Arrays;

@MyComponent
public class MyJdbcTemplate {

    @MyAutowired
    private DataSource dataSource;

    @MyAutowired(required = false)
    private TransactionManager transactionManager;

    private Connection getConnection() throws SQLException {
        if (transactionManager != null && transactionManager.hasActiveTransaction()) {
            System.out.println("  🔗 Используем connection из транзакции");
            return transactionManager.getCurrentConnection();
        }
        System.out.println("  🔗 Используем DataSource connection");
        return dataSource.getConnection();
    }

    public <T> List<T> query(String sql, RowMapper<T> rowMapper, Object... params) {
        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            setParameters(stmt, params);
            ResultSet rs = stmt.executeQuery();
            List<T> results = new ArrayList<>();
            int rowNum = 0;
            while (rs.next()) {
                results.add(rowMapper.mapRow(rs, rowNum++));
            }
            return results;
        } catch (Exception e) {
            throw new RuntimeException("Query failed: " + sql, e);
        }
    }

    public <T> T queryForObject(String sql, RowMapper<T> rowMapper, Object... params) {
        List<T> results = query(sql, rowMapper, params);
        return results.isEmpty() ? null : results.get(0);
    }

    public int update(String sql, Object... params) {
        System.out.println("\n=== MyJdbcTemplate.update() ===");
        System.out.println("SQL: " + sql);
        System.out.println("Params: " + Arrays.toString(params));

        Connection conn = null;
        PreparedStatement stmt = null;

        try {
            conn = getConnection();
            System.out.println("Connection получен: " + conn.getClass().getSimpleName());

            stmt = conn.prepareStatement(sql);
            System.out.println("PreparedStatement создан");

            setParameters(stmt, params);
            System.out.println("Параметры установлены");

            int result = stmt.executeUpdate();
            System.out.println("executeUpdate() вернул: " + result);

            return result;

        } catch (SQLException e) {
            System.err.println("SQLException: " + e.getMessage());
            System.err.println("SQLState: " + e.getSQLState());
            System.err.println("ErrorCode: " + e.getErrorCode());
            e.printStackTrace();
            throw new RuntimeException("Update failed: " + sql, e);

        } catch (Exception e) {
            System.err.println("Exception: " + e.getClass().getName() + ": " + e.getMessage());
            e.printStackTrace();
            throw new RuntimeException("Update failed: " + sql, e);

        } finally {
            try {
                if (stmt != null) stmt.close();
                // Не закрываем connection, если он из транзакции
                if (transactionManager == null || !transactionManager.hasActiveTransaction()) {
                    if (conn != null) conn.close();
                }
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }

    public Long insertAndGetKey(String sql, Object... params) {
        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            setParameters(stmt, params);
            stmt.executeUpdate();
            ResultSet generatedKeys = stmt.getGeneratedKeys();
            if (generatedKeys.next()) {
                return generatedKeys.getLong(1);
            }
            return null;
        } catch (Exception e) {
            throw new RuntimeException("Insert failed: " + sql, e);
        }
    }

    private void setParameters(PreparedStatement stmt, Object[] params) throws SQLException {
        if (params == null) return;
        for (int i = 0; i < params.length; i++) {
            System.out.println("  setObject(" + (i + 1) + ", " + params[i] + ")");
            stmt.setObject(i + 1, params[i]);
        }
    }
}