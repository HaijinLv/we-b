package com.haijin.graphics.graphicsapiserver.entity;

import java.time.LocalDateTime;
import java.util.Map; // 用于接收非结构化的 JSON 数据


public class GraphicsProject {
    private Long id;
    private Long userId;
    private String projectName;
    private String projectType;
    private String sourceFileUrl;

    // 我们在实体类中先用 Map (或者后续自定义的 CanvasState 类) 来接管复杂的 JSON 数据
    // 后续我们将用 MyBatis 的 TypeHandler 让它和数据库的 JSON 字段无缝转换
    private Map<String, Object> canvasState;

    private LocalDateTime createTime;
    private LocalDateTime updateTime;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getProjectName() {
        return projectName;
    }

    public void setProjectName(String projectName) {
        this.projectName = projectName;
    }

    public String getSourceFileUrl() {
        return sourceFileUrl;
    }

    public void setSourceFileUrl(String sourceFileUrl) {
        this.sourceFileUrl = sourceFileUrl;
    }

    public String getProjectType() {
        return projectType;
    }

    public void setProjectType(String projectType) {
        this.projectType = projectType;
    }

    public Map<String, Object> getCanvasState() {
        return canvasState;
    }

    public void setCanvasState(Map<String, Object> canvasState) {
        this.canvasState = canvasState;
    }

    public LocalDateTime getCreateTime() {
        return createTime;
    }

    public void setCreateTime(LocalDateTime createTime) {
        this.createTime = createTime;
    }

    public LocalDateTime getUpdateTime() {
        return updateTime;
    }

    public void setUpdateTime(LocalDateTime updateTime) {
        this.updateTime = updateTime;
    }
}