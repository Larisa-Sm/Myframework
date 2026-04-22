package com.myframework.jdbc;

import com.myframework.annotations.MyAutowired;
import com.myframework.annotations.MyComponent;
import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;

@MyComponent
public class TransactionManager {

    @MyAutowired
    private DataSource dataSource;

    private final ThreadLocal<Connection> connectionHolder = new ThreadLocal<>();

    public void begin() {
        if (hasActiveTransaction()) {
            return;
        }
        try {
            Connection conn = dataSource.getConnection();
            conn.setAutoCommit(false);
            connectionHolder.set(conn);
            System.out.println("  🔄 Транзакция начата");
        } catch (SQLException e) {
            throw new RuntimeException("Failed to begin transaction", e);
        }
    }

    public void commit() {
        Connection conn = connectionHolder.get();
        if (conn == null) {
            throw new IllegalStateException("No active transaction to commit");
        }
        try {
            conn.commit();
            System.out.println("  ✅ Транзакция закоммичена");
        } catch (SQLException e) {
            throw new RuntimeException("Failed to commit transaction", e);
        } finally {
            closeAndCleanup(conn);
        }
    }

    public void rollback() {
        Connection conn = connectionHolder.get();
        if (conn == null) {
            return;
        }
        try {
            conn.rollback();
            System.out.println("  ❌ Транзакция откачена");
        } catch (SQLException e) {
            throw new RuntimeException("Failed to rollback transaction", e);
        } finally {
            closeAndCleanup(conn);
        }
    }

    private void closeAndCleanup(Connection conn) {
        try {
            if (conn != null && !conn.isClosed()) {
                conn.close();
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            connectionHolder.remove();
        }
    }

    public boolean hasActiveTransaction() {
        return connectionHolder.get() != null;
    }

    public Connection getCurrentConnection() {
        return connectionHolder.get();
    }
}