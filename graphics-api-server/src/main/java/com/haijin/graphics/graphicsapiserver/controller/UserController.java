package com.haijin.graphics.graphicsapiserver.controller;

import com.haijin.graphics.graphicsapiserver.common.Result;
import com.haijin.graphics.graphicsapiserver.common.ResultCode;
import com.haijin.graphics.graphicsapiserver.entity.User;
import com.haijin.graphics.graphicsapiserver.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/user")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    private User requireLogin(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null) return null;
        return (User) session.getAttribute("user");
    }

    private void updateSession(HttpServletRequest request, User user) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            user.setPassword(null);
            session.setAttribute("user", user);
        }
    }

    @GetMapping("/profile")
    public Result<Map<String, Object>> getProfile(HttpServletRequest request) {
        User sessionUser = requireLogin(request);
        if (sessionUser == null) return Result.error(ResultCode.UNAUTHORIZED);

        User user = userService.getProfile(sessionUser.getId());
        if (user == null) return Result.error(ResultCode.NOT_FOUND);

        Map<String, Object> data = new HashMap<>();
        data.put("id", user.getId());
        data.put("username", user.getUsername());
        data.put("email", user.getEmail());
        data.put("createTime", user.getCreateTime());
        data.put("updateTime", user.getUpdateTime());
        return Result.success(data);
    }

    @PutMapping("/profile")
    public Result<Map<String, Object>> updateProfile(@RequestBody Map<String, String> body, HttpServletRequest request) {
        User sessionUser = requireLogin(request);
        if (sessionUser == null) return Result.error(ResultCode.UNAUTHORIZED);

        try {
            String email = body.getOrDefault("email", "");
            User updated = userService.updateProfile(sessionUser.getId(), email);
            updateSession(request, updated);

            Map<String, Object> data = new HashMap<>();
            data.put("email", updated.getEmail());
            return Result.success("个人信息更新成功", data);
        } catch (RuntimeException e) {
            return Result.error(400, e.getMessage());
        }
    }

    @PutMapping("/password")
    public Result<String> updatePassword(@RequestBody Map<String, String> body, HttpServletRequest request) {
        User sessionUser = requireLogin(request);
        if (sessionUser == null) return Result.error(ResultCode.UNAUTHORIZED);

        String oldPassword = body.get("oldPassword");
        String newPassword = body.get("newPassword");
        if (oldPassword == null || newPassword == null || newPassword.length() < 6) {
            return Result.error(400, "新密码至少6位");
        }

        try {
            userService.updatePassword(sessionUser.getId(), oldPassword, newPassword);
            return Result.success("密码修改成功");
        } catch (RuntimeException e) {
            return Result.error(400, e.getMessage());
        }
    }

    @PutMapping("/username")
    public Result<Map<String, Object>> updateUsername(@RequestBody Map<String, String> body, HttpServletRequest request) {
        User sessionUser = requireLogin(request);
        if (sessionUser == null) return Result.error(ResultCode.UNAUTHORIZED);

        String newUsername = body.get("username");
        if (newUsername == null || newUsername.trim().isEmpty()) {
            return Result.error(400, "用户名不能为空");
        }

        try {
            User updated = userService.updateUsername(sessionUser.getId(), newUsername.trim());
            updateSession(request, updated);

            Map<String, Object> data = new HashMap<>();
            data.put("username", updated.getUsername());
            return Result.success("用户名修改成功", data);
        } catch (RuntimeException e) {
            if (ResultCode.USERNAME_EXISTS.getMessage().equals(e.getMessage())) {
                return Result.error(ResultCode.USERNAME_EXISTS);
            }
            return Result.error(400, e.getMessage());
        }
    }
}
