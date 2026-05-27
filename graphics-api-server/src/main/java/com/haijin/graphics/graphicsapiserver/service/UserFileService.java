package com.haijin.graphics.graphicsapiserver.service;

import com.haijin.graphics.graphicsapiserver.entity.UserFile;
import com.haijin.graphics.graphicsapiserver.mapper.UserFileMapper;
import org.springframework.stereotype.Service;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

@Service
public class UserFileService {

    private static final Path BASE_PATH = Paths.get("D:/graphics_uploads");
    private final UserFileMapper userFileMapper;

    public UserFileService(UserFileMapper userFileMapper) {
        this.userFileMapper = userFileMapper;
    }

    private void resolveFileUrl(UserFile f) {
        try {
            Path filePath = Paths.get(f.getFilePath());
            String relative = BASE_PATH.relativize(filePath).toString().replace("\\", "/");
            f.setFileUrl("http://localhost:8080/uploads/" + relative);
        } catch (Exception e) {
            f.setFileUrl("http://localhost:8080/uploads/" + f.getStoredName());
        }
    }

    public UserFile saveFile(UserFile file) {
        userFileMapper.insertFile(file);
        UserFile saved = userFileMapper.selectById(file.getId());
        resolveFileUrl(saved);
        return saved;
    }

    public List<UserFile> listByUser(Long userId) {
        List<UserFile> files = userFileMapper.selectByUserId(userId);
        for (UserFile f : files) {
            resolveFileUrl(f);
        }
        return files;
    }

    public List<UserFile> listByUserAndTypes(Long userId, List<String> types) {
        List<UserFile> files = userFileMapper.selectByUserIdAndTypes(userId, types);
        for (UserFile f : files) {
            resolveFileUrl(f);
        }
        return files;
    }

    public UserFile getById(Long id) {
        return userFileMapper.selectById(id);
    }

    public boolean deleteById(Long id, Long userId) {
        UserFile file = userFileMapper.selectById(id);
        if (file == null || !file.getUserId().equals(userId)) {
            return false;
        }
        userFileMapper.deleteById(id);
        return true;
    }
}
