package com.haijin.graphics.graphicsapiserver.service;

import com.haijin.graphics.graphicsapiserver.entity.GraphicsProject;
import com.haijin.graphics.graphicsapiserver.mapper.GraphicsProjectMapper;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ProjectService {

    private final GraphicsProjectMapper projectMapper;

    public ProjectService(GraphicsProjectMapper projectMapper) {
        this.projectMapper = projectMapper;
    }

    public GraphicsProject saveProject(GraphicsProject project, Long userId) {
        project.setUserId(userId);

        // 检查同用户同类型下项目名称是否重复
        Long excludeId = (project.getId() != null && project.getId() > 0) ? project.getId() : null;
        int count = projectMapper.countByUserIdAndTypeAndName(userId, project.getProjectType(), project.getProjectName(), excludeId);
        if (count > 0) {
            throw new IllegalArgumentException("同类型下项目名称已存在");
        }

        if (project.getId() != null && project.getId() > 0) {
            projectMapper.updateCanvasState(project);
        } else {
            projectMapper.insertProject(project);
        }
        return projectMapper.selectProjectById(project.getId());
    }

    public List<GraphicsProject> listProjects(Long userId, String projectType) {
        List<GraphicsProject> projects = projectMapper.selectProjectsByUserId(userId);
        if (projectType != null && !projectType.isEmpty()) {
            projects.removeIf(p -> !projectType.equals(p.getProjectType()));
        }
        return projects;
    }

    public GraphicsProject getProject(Long id, Long userId) {
        GraphicsProject project = projectMapper.selectProjectById(id);
        if (project == null || !project.getUserId().equals(userId)) {
            return null;
        }
        return project;
    }

    public boolean deleteProject(Long id, Long userId) {
        GraphicsProject project = projectMapper.selectProjectById(id);
        if (project == null || !project.getUserId().equals(userId)) {
            return false;
        }
        projectMapper.deleteProjectById(id);
        return true;
    }
}
