package org.example.repository;

import com.myframework.annotations.MyAutowired;
import com.myframework.annotations.MyComponent;
import com.myframework.jdbc.MyJdbcTemplate;
import com.myframework.jdbc.RowMapper;
import org.example.model.Task;
import java.util.List;

@MyComponent
public class TaskRepository {

    @MyAutowired
    private MyJdbcTemplate jdbcTemplate;

    private final RowMapper<Task> taskMapper = (rs, rowNum) ->
            new Task(rs.getLong("id"), rs.getString("title"), rs.getString("description"), rs.getString("status"), rs.getLong("user_id"));

    public List<Task> findByUserId(Long userId) {
        System.out.println("📂 TaskRepository.findByUserId(" + userId + ")");
        String sql = "SELECT * FROM tasks WHERE user_id = ?";
        List<Task> tasks = jdbcTemplate.query(sql, taskMapper, userId);
        System.out.println("  SQL: " + sql);
        System.out.println("  userId: " + userId);
        System.out.println("  Результатов: " + tasks.size());
        return tasks;
    }

    public void save(Task task) {
        jdbcTemplate.update("INSERT INTO tasks (title, description, status, user_id) VALUES (?, ?, ?, ?)",
                task.getTitle(), task.getDescription(), task.getStatus(), task.getUserId());
    }

    public void update(Task task) {
        jdbcTemplate.update("UPDATE tasks SET title = ?, description = ?, status = ? WHERE id = ?",
                task.getTitle(), task.getDescription(), task.getStatus(), task.getId());
    }

    public void delete(Long id) {
        jdbcTemplate.update("DELETE FROM tasks WHERE id = ?", id);
    }
}