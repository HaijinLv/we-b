package com.haijin.graphics.graphicsapiserver.controller;

import com.haijin.graphics.graphicsapiserver.common.Result;
import com.haijin.graphics.graphicsapiserver.common.ResultCode;
import com.haijin.graphics.graphicsapiserver.entity.GraphicsProject;
import com.haijin.graphics.graphicsapiserver.entity.User;
import com.haijin.graphics.graphicsapiserver.service.ProjectService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/project")
public class ProjectController {

    private static final Logger log = LoggerFactory.getLogger(ProjectController.class);
    private final ProjectService projectService;

    public ProjectController(ProjectService projectService) {
        this.projectService = projectService;
    }

    private Long getUserId(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null) return null;
        User user = (User) session.getAttribute("user");
        return user != null ? user.getId() : null;
    }

    @PostMapping("/save")
    public Result<Map<String, Object>> save(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        try {
            Long userId = getUserId(request);
            if (userId == null) {
                return Result.error(ResultCode.UNAUTHORIZED);
            }

            GraphicsProject project = new GraphicsProject();
            Object idObj = body.get("id");
            if (idObj != null && idObj instanceof Number) {
                project.setId(((Number) idObj).longValue());
            }
            project.setProjectName((String) body.getOrDefault("projectName", "未命名项目"));
            project.setProjectType((String) body.getOrDefault("projectType", "2D_PIXEL"));

            @SuppressWarnings("unchecked")
            Map<String, Object> canvasState = (Map<String, Object>) body.get("canvasState");
            project.setCanvasState(canvasState);

            // Extract model URLs from imported objects for source_file_url
            if (canvasState != null) {
                Object objectsObj = canvasState.get("objects");
                if (objectsObj instanceof List) {
                    List<?> objects = (List<?>) objectsObj;
                    StringBuilder urls = new StringBuilder();
                    for (Object obj : objects) {
                        if (obj instanceof Map) {
                            Map<?, ?> objMap = (Map<?, ?>) obj;
                            if ("imported".equals(objMap.get("type"))) {
                                Object modelUrl = objMap.get("modelUrl");
                                if (modelUrl != null && !modelUrl.toString().isEmpty()) {
                                    if (urls.length() > 0) urls.append(",");
                                    urls.append(modelUrl.toString());
                                }
                            }
                        }
                    }
                    if (urls.length() > 0) {
                        project.setSourceFileUrl(urls.toString());
                    }
                }
            }

            GraphicsProject saved = projectService.saveProject(project, userId);
            Map<String, Object> data = new java.util.HashMap<>();
            data.put("id", saved.getId());
            return Result.success("保存成功", data);
        } catch (IllegalArgumentException e) {
            return Result.error(ResultCode.PROJECT_NAME_EXISTS);
        } catch (Exception e) {
            log.error("保存项目失败", e);
            return Result.error(500, "保存失败: " + e.getMessage());
        }
    }

    @GetMapping("/list")
    public Result<List<GraphicsProject>> list(@RequestParam(required = false) String projectType, HttpServletRequest request) {
        Long userId = getUserId(request);
        if (userId == null) {
            return Result.error(ResultCode.UNAUTHORIZED);
        }
        List<GraphicsProject> projects = projectService.listProjects(userId, projectType);
        // 清除 canvasState 以减少数据传输
        projects.forEach(p -> p.setCanvasState(null));
        return Result.success(projects);
    }

    @GetMapping("/{id}")
    public Result<GraphicsProject> load(@PathVariable Long id, HttpServletRequest request) {
        Long userId = getUserId(request);
        if (userId == null) {
            return Result.error(ResultCode.UNAUTHORIZED);
        }
        GraphicsProject project = projectService.getProject(id, userId);
        if (project == null) {
            return Result.error(ResultCode.NOT_FOUND);
        }
        return Result.success(project);
    }

    @DeleteMapping("/{id}")
    public Result<String> delete(@PathVariable Long id, HttpServletRequest request) {
        Long userId = getUserId(request);
        if (userId == null) {
            return Result.error(ResultCode.UNAUTHORIZED);
        }
        boolean deleted = projectService.deleteProject(id, userId);
        if (!deleted) {
            return Result.error(ResultCode.NOT_FOUND);
        }
        return Result.success("删除成功");
    }
}
