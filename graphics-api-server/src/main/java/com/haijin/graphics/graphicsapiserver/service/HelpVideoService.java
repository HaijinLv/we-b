package com.haijin.graphics.graphicsapiserver.service;

import com.haijin.graphics.graphicsapiserver.entity.HelpVideo;
import com.haijin.graphics.graphicsapiserver.mapper.HelpVideoMapper;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.UUID;

@Service
public class HelpVideoService {

    private static final String VIDEO_DIR = "D:/graphics_uploads/videos/";
    private final HelpVideoMapper videoMapper;

    public HelpVideoService(HelpVideoMapper videoMapper) {
        this.videoMapper = videoMapper;
    }

    public HelpVideo uploadVideo(MultipartFile file, String title, String description, Long uploaderId) throws IOException {
        String originalName = file.getOriginalFilename();
        String extension = "";
        if (originalName != null && originalName.contains(".")) {
            extension = originalName.substring(originalName.lastIndexOf("."));
        }
        String storedName = UUID.randomUUID().toString().replace("-", "") + extension;

        File dir = new File(VIDEO_DIR);
        if (!dir.exists()) dir.mkdirs();

        File dest = new File(VIDEO_DIR + storedName);
        file.transferTo(dest);

        HelpVideo video = new HelpVideo();
        video.setTitle(title != null ? title : originalName);
        video.setDescription(description != null ? description : "");
        video.setStoredName(storedName);
        video.setOriginalName(originalName);
        video.setFilePath(dest.getAbsolutePath());
        video.setFileSize(file.getSize());
        video.setUploaderId(uploaderId);
        videoMapper.insertVideo(video);
        return video;
    }

    public List<HelpVideo> listVideos() {
        return videoMapper.selectAll();
    }

    public HelpVideo getVideo(Long id) {
        return videoMapper.selectById(id);
    }

    public boolean deleteVideo(Long id) {
        HelpVideo video = videoMapper.selectById(id);
        if (video == null) return false;
        File file = new File(video.getFilePath());
        if (file.exists()) file.delete();
        videoMapper.deleteById(id);
        return true;
    }

    public String getVideoUrl(HelpVideo video) {
        return "http://localhost:8080/uploads/videos/" + video.getStoredName();
    }
}
