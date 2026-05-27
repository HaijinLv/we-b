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
@RequestMapping("/api/auth")
public class AuthController {

    private final UserService userService;

    public AuthController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/check-username")
    public Result<Map<String, Boolean>> checkUsername(@RequestParam String username) {
        Map<String, Boolean> data = new HashMap<>();
        data.put("exists", userService.usernameExists(username));
        return Result.success(data);
    }

    @PostMapping("/register")
    public Result<String> register(@RequestBody Map<String, String> body) {
        String username = body.get("username");
        String password = body.get("password");
        String email = body.getOrDefault("email", "");

        if (username == null || username.trim().isEmpty() || password == null || password.isEmpty()) {
            return Result.error(ResultCode.PARAM_ERROR);
        }

        try {
            userService.register(username.trim(), password, email);
            return Result.success("注册成功");
        } catch (RuntimeException e) {
            if (ResultCode.USERNAME_EXISTS.getMessage().equals(e.getMessage())) {
                return Result.error(ResultCode.USERNAME_EXISTS);
            }
            throw e;
        }
    }

    @PostMapping("/login")
    public Result<Map<String, Object>> login(@RequestBody Map<String, String> body, HttpServletRequest request) {
        String username = body.get("username");
        String password = body.get("password");

        if (username == null || password == null) {
            return Result.error(ResultCode.PARAM_ERROR);
        }

        try {
            User user = userService.login(username.trim(), password);
            HttpSession session = request.getSession(true);
            session.setAttribute("user", user);

            Map<String, Object> data = new HashMap<>();
            data.put("username", user.getUsername());
            data.put("email", user.getEmail());
            data.put("redirectUrl", "/2d/polygon-fill");
            return Result.success("登录成功", data);
        } catch (RuntimeException e) {
            if (ResultCode.LOGIN_FAILED.getMessage().equals(e.getMessage())) {
                return Result.error(ResultCode.LOGIN_FAILED);
            }
            throw e;
        }
    }

    @PostMapping("/logout")
    public Result<String> logout(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        return Result.success("已退出登录");
    }

    @GetMapping("/session")
    public Result<Map<String, Object>> session(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        Map<String, Object> data = new HashMap<>();

        if (session != null && session.getAttribute("user") != null) {
            User user = (User) session.getAttribute("user");
            data.put("loggedIn", true);
            data.put("username", user.getUsername());
            data.put("email", user.getEmail());
        } else {
            data.put("loggedIn", false);
        }
        return Result.success(data);
    }
}
