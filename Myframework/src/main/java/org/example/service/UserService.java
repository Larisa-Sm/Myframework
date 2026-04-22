package org.example.service;

import com.myframework.annotations.MyAutowired;
import com.myframework.annotations.MyComponent;
import com.myframework.annotations.MyLogged;
import com.myframework.annotations.MyTransactional;
import org.example.model.User;
import org.example.repository.UserRepository;
import java.util.List;

@MyComponent
public class UserService {

    @MyAutowired
    private UserRepository userRepository;

    @MyLogged
    public List<User> getAllUsers() {
        return userRepository.findAll();
    }

    @MyTransactional
    @MyLogged
    public void createUser(User user) {
        userRepository.save(user);
    }
}