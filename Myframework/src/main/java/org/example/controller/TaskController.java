package org.example.controller;

import com.myframework.annotations.*;
import org.example.model.Task;
import org.example.model.User;
import org.example.service.TaskService;
import org.example.service.UserService;
import java.util.List;
import java.util.Map;

@MyComponent
@MyController
public class TaskController {

    @MyAutowired
    private UserService userService;

    @MyAutowired
    private TaskService taskService;

    @MyRequestMapping(value = "/users", method = "GET")
    public List<User> getUsers() {
        System.out.println("📋 GET /users");
        return userService.getAllUsers();
    }

    @MyRequestMapping(value = "/users", method = "POST")
    public Map<String, String> createUser(@MyRequestBody User user) {
        System.out.println("📝 POST /users");
        System.out.println("  Получен user: " + user);

        if (user == null) {
            System.err.println("  ❌ user is NULL!");
            return Map.of("error", "user is null");
        }

        try {
            userService.createUser(user);
            System.out.println("  ✅ User created: " + user.getName());
            return Map.of("status", "created");
        } catch (Exception e) {
            System.err.println("  ❌ Error: " + e.getMessage());
            e.printStackTrace();
            return Map.of("error", e.getMessage());
        }
    }

    @MyRequestMapping(value = "/users/{id}/tasks", method = "GET")
    public List<Task> getUserTasks(@MyPathVariable("id") Long userId) {
        System.out.println("📋 GET /users/" + userId + "/tasks");
        return taskService.getTasksByUser(userId);
    }

    @MyRequestMapping(value = "/tasks", method = "POST")
    public Map<String, String> createTask(@MyRequestBody Task task) {
        System.out.println("📝 POST /tasks");
        System.out.println("  Получен task: " + task);
        System.out.println("  title: " + (task != null ? task.getTitle() : "null"));
        System.out.println("  userId: " + (task != null ? task.getUserId() : "null"));

        if (task == null) {
            System.err.println("  ❌ task is NULL!");
            return Map.of("error", "task is null");
        }

        try {
            taskService.createTask(task);
            System.out.println("  ✅ Task created: " + task.getTitle());
            return Map.of("status", "created");
        } catch (Exception e) {
            System.err.println("  ❌ Error: " + e.getMessage());
            e.printStackTrace();
            return Map.of("error", e.getMessage());
        }
    }

    @MyRequestMapping(value = "/tasks/{id}", method = "PUT")
    public Map<String, String> updateTask(@MyPathVariable("id") Long id, @MyRequestBody Task task) {
        System.out.println("📝 PUT /tasks/" + id);
        task.setId(id);

        try {
            taskService.updateTask(task);
            System.out.println("  ✅ Task updated: " + id);
            return Map.of("status", "updated");
        } catch (Exception e) {
            System.err.println("  ❌ Error: " + e.getMessage());
            e.printStackTrace();
            return Map.of("error", e.getMessage());
        }
    }

    @MyRequestMapping(value = "/tasks/{id}", method = "DELETE")
    public Map<String, String> deleteTask(@MyPathVariable("id") Long id) {
        System.out.println("📝 DELETE /tasks/" + id);

        try {
            taskService.deleteTask(id);
            System.out.println("  ✅ Task deleted: " + id);
            return Map.of("status", "deleted");
        } catch (Exception e) {
            System.err.println("  ❌ Error: " + e.getMessage());
            e.printStackTrace();
            return Map.of("error", e.getMessage());
        }
    }
}