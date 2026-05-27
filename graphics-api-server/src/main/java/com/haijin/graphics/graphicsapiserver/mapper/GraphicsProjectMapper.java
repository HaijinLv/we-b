package com.haijin.graphics.graphicsapiserver.mapper;

import com.haijin.graphics.graphicsapiserver.entity.GraphicsProject;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.util.List;

@Mapper
public interface GraphicsProjectMapper {

    // 保存一个新的图形工程
    int insertProject(GraphicsProject project);

    // 更新画布状态 (核心高频操作)
    int updateCanvasState(GraphicsProject project);

    // 根据用户 ID 查询所有项目列表
    List<GraphicsProject> selectProjectsByUserId(Long userId);

    // 根据项目 ID 查询单个项目详情
    GraphicsProject selectProjectById(Long id);

    // 删除项目
    int deleteProjectById(Long id);

    // 检查同用户同类型下项目名是否已存在
    int countByUserIdAndTypeAndName(@Param("userId") Long userId, @Param("projectType") String projectType, @Param("projectName") String projectName, @Param("excludeId") Long excludeId);
}