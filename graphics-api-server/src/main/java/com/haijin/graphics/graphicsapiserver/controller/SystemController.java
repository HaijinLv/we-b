package com.haijin.graphics.graphicsapiserver.controller;

import com.haijin.graphics.graphicsapiserver.common.Result;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/system")
public class SystemController {

    @GetMapping("/ping")
    public Result<Map<String, Object>> ping() {
        Map<String, Object> serverInfo = new HashMap<>();
        serverInfo.put("status", "UP");
        serverInfo.put("server", "Embedded Tomcat");
        serverInfo.put("environment", "JDK 17 & Spring Boot 3.x");

        // 优雅地包裹并返回统一 JSON 结构
        return Result.success("Tomcat服务器运转正常", serverInfo);
    }
}