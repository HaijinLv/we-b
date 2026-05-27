package com.haijin.graphics.graphicsapiserver.service;

import com.haijin.graphics.graphicsapiserver.common.ResultCode;
import com.haijin.graphics.graphicsapiserver.entity.User;
import com.haijin.graphics.graphicsapiserver.mapper.UserMapper;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class UserService {

    private final UserMapper userMapper;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    public UserService(UserMapper userMapper) {
        this.userMapper = userMapper;
    }

    public boolean usernameExists(String username) {
        return userMapper.countByUsername(username) > 0;
    }

    public User register(String username, String password, String email) {
        if (usernameExists(username)) {
            throw new RuntimeException(ResultCode.USERNAME_EXISTS.getMessage());
        }
        User user = new User();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(password));
        user.setEmail(email);
        userMapper.insertUser(user);
        return user;
    }

    public User login(String username, String rawPassword) {
        User user = userMapper.selectByUsername(username);
        if (user == null) {
            throw new RuntimeException(ResultCode.LOGIN_FAILED.getMessage());
        }
        if (!passwordEncoder.matches(rawPassword, user.getPassword())) {
            throw new RuntimeException(ResultCode.LOGIN_FAILED.getMessage());
        }
        user.setPassword(null);
        return user;
    }

    public User getProfile(Long userId) {
        User user = userMapper.selectById(userId);
        if (user != null) {
            user.setPassword(null);
        }
        return user;
    }

    public User updateProfile(Long userId, String email) {
        User user = userMapper.selectById(userId);
        if (user == null) throw new RuntimeException("用户不存在");
        user.setEmail(email);
        userMapper.updateUser(user);
        user.setPassword(null);
        return user;
    }

    public void updatePassword(Long userId, String oldPassword, String newPassword) {
        User user = userMapper.selectById(userId);
        if (user == null) throw new RuntimeException("用户不存在");
        if (!passwordEncoder.matches(oldPassword, user.getPassword())) {
            throw new RuntimeException("原密码错误");
        }
        user.setPassword(passwordEncoder.encode(newPassword));
        userMapper.updateUser(user);
    }

    public User updateUsername(Long userId, String newUsername) {
        if (usernameExists(newUsername)) {
            throw new RuntimeException(ResultCode.USERNAME_EXISTS.getMessage());
        }
        User user = userMapper.selectById(userId);
        if (user == null) throw new RuntimeException("用户不存在");
        user.setUsername(newUsername);
        userMapper.updateUser(user);
        user.setPassword(null);
        return user;
    }
}
