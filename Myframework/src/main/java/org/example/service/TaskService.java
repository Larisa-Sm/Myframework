package org.example.service;

import com.myframework.annotations.MyAutowired;
import com.myframework.annotations.MyComponent;
import com.myframework.annotations.MyLogged;
import com.myframework.annotations.MyTransactional;
import org.example.model.Task;
import org.example.repository.TaskRepository;
import java.util.List;

@MyComponent
public class TaskService {

    @MyAutowired
    private TaskRepository taskRepository;

    @MyLogged
    public List<Task> getTasksByUser(Long userId) {
        System.out.println("🔍 TaskService.getTasksByUser(" + userId + ")");
        List<Task> tasks = taskRepository.findByUserId(userId);
        System.out.println("  Найдено задач: " + tasks.size());
        return tasks;
    }

    @MyTransactional
    @MyLogged
    public void createTask(Task task) {
        taskRepository.save(task);
    }

    @MyTransactional
    @MyLogged
    public void updateTask(Task task) {
        taskRepository.update(task);
    }

    @MyTransactional
    @MyLogged
    public void deleteTask(Long id) {
        taskRepository.delete(id);
    }
}