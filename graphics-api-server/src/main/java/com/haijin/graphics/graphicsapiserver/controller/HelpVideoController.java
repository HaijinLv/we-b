package com.haijin.graphics.graphicsapiserver.controller;

import com.haijin.graphics.graphicsapiserver.common.Result;
import com.haijin.graphics.graphicsapiserver.common.ResultCode;
import com.haijin.graphics.graphicsapiserver.entity.HelpVideo;
import com.haijin.graphics.graphicsapiserver.entity.User;
import com.haijin.graphics.graphicsapiserver.service.HelpVideoService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/help")
public class HelpVideoController {

    private final HelpVideoService videoService;

    public HelpVideoController(HelpVideoService videoService) {
        this.videoService = videoService;
    }

    private User requireLogin(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null) return null;
        return (User) session.getAttribute("user");
    }

    private boolean isAdmin(User user) {
        return user != null && "admin".equals(user.getUsername());
    }

    @PostMapping("/video/upload")
    public Result<Map<String, Object>> upload(@RequestParam("file") MultipartFile file,
                                               @RequestParam(value = "title", required = false) String title,
                                               @RequestParam(value = "description", required = false) String description,
                                               HttpServletRequest request) {
        User user = requireLogin(request);
        if (user == null) return Result.error(ResultCode.UNAUTHORIZED);
        if (!isAdmin(user)) return Result.error(ResultCode.FORBIDDEN);

        if (file.isEmpty()) return Result.error(400, "视频文件不能为空");

        try {
            HelpVideo video = videoService.uploadVideo(file, title, description, user.getId());
            Map<String, Object> data = new HashMap<>();
            data.put("id", video.getId());
            data.put("title", video.getTitle());
            data.put("url", videoService.getVideoUrl(video));
            return Result.success("视频上传成功", data);
        } catch (Exception e) {
            return Result.error(500, "上传失败: " + e.getMessage());
        }
    }

    @GetMapping("/videos")
    public Result<List<Map<String, Object>>> list(HttpServletRequest request) {
        User user = requireLogin(request);
        if (user == null) return Result.error(ResultCode.UNAUTHORIZED);

        List<HelpVideo> videos = videoService.listVideos();
        List<Map<String, Object>> list = videos.stream().map(v -> {
            Map<String, Object> map = new HashMap<>();
            map.put("id", v.getId());
            map.put("title", v.getTitle());
            map.put("description", v.getDescription());
            map.put("originalName", v.getOriginalName());
            map.put("fileSize", v.getFileSize());
            map.put("url", videoService.getVideoUrl(v));
            map.put("createTime", v.getCreateTime());
            return map;
        }).toList();
        return Result.success(list);
    }

    @DeleteMapping("/video/{id}")
    public Result<String> delete(@PathVariable Long id, HttpServletRequest request) {
        User user = requireLogin(request);
        if (user == null) return Result.error(ResultCode.UNAUTHORIZED);
        if (!isAdmin(user)) return Result.error(ResultCode.FORBIDDEN);

        boolean deleted = videoService.deleteVideo(id);
        if (!deleted) return Result.error(ResultCode.NOT_FOUND);
        return Result.success("删除成功");
    }
}
