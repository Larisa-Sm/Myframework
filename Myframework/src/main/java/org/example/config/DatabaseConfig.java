package org.example.config;

import com.myframework.annotations.MyAutowired;
import com.myframework.annotations.MyComponent;
import com.myframework.annotations.MyPostConstruct;
import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.Statement;

@MyComponent
public class DatabaseConfig {

    @MyAutowired
    private DataSource dataSource;

    @MyPostConstruct
    public void init() {
        createTables();
        insertTestData();
    }

    private void createTables() {
        try (Connection conn = dataSource.getConnection();
             Statement stmt = conn.createStatement()) {

            stmt.execute(
                    "CREATE TABLE IF NOT EXISTS users (" +
                            "id BIGINT AUTO_INCREMENT PRIMARY KEY, " +
                            "name VARCHAR(100) NOT NULL, " +
                            "email VARCHAR(100) NOT NULL UNIQUE" +
                            ")"
            );

            stmt.execute(
                    "CREATE TABLE IF NOT EXISTS tasks (" +
                            "id BIGINT AUTO_INCREMENT PRIMARY KEY, " +
                            "title VARCHAR(200) NOT NULL, " +
                            "description TEXT, " +
                            "status VARCHAR(20) DEFAULT 'PENDING', " +
                            "user_id BIGINT NOT NULL, " +
                            "FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE" +
                            ")"
            );

            System.out.println("  ✅ Таблицы созданы");

        } catch (Exception e) {
            throw new RuntimeException("Failed to create tables", e);
        }
    }

    private void insertTestData() {
        try (Connection conn = dataSource.getConnection();
             Statement stmt = conn.createStatement()) {

            stmt.execute(
                    "MERGE INTO users (id, name, email) VALUES " +
                            "(1, 'Alice', 'alice@example.com'), " +
                            "(2, 'Bob', 'bob@example.com')"
            );

            stmt.execute(
                    "MERGE INTO tasks (id, title, status, user_id) VALUES " +
                            "(1, 'Write code', 'PENDING', 1), " +
                            "(2, 'Test app', 'DONE', 1)"
            );

            System.out.println("  ✅ Тестовые данные добавлены");

        } catch (Exception e) {
            System.out.println("  ⚠️ Тестовые данные уже существуют");
        }
    }
}