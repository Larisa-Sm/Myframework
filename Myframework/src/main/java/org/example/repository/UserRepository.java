package org.example.repository;

import com.myframework.annotations.MyAutowired;
import com.myframework.annotations.MyComponent;
import com.myframework.jdbc.MyJdbcTemplate;
import com.myframework.jdbc.RowMapper;
import org.example.model.User;
import java.util.List;

@MyComponent
public class UserRepository {

    @MyAutowired
    private MyJdbcTemplate jdbcTemplate;

    private final RowMapper<User> userMapper = (rs, rowNum) ->
            new User(rs.getLong("id"), rs.getString("name"), rs.getString("email"));

    public List<User> findAll() {
        return jdbcTemplate.query("SELECT * FROM users", userMapper);
    }

    public User findById(Long id) {
        List<User> users = jdbcTemplate.query("SELECT * FROM users WHERE id = ?", userMapper, id);
        return users.isEmpty() ? null : users.get(0);
    }

    public void save(User user) {
        String sql = "INSERT INTO users (name, email) VALUES (?, ?)";
        System.out.println("  SQL: " + sql);
        System.out.println("  name: " + user.getName());
        System.out.println("  email: " + user.getEmail());
        jdbcTemplate.update(sql, user.getName(), user.getEmail());
    }
}