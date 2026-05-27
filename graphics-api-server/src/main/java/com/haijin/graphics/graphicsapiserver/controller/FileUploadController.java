package com.haijin.graphics.graphicsapiserver.controller;

import com.haijin.graphics.graphicsapiserver.common.Result;
import com.haijin.graphics.graphicsapiserver.common.ResultCode;
import com.haijin.graphics.graphicsapiserver.dto.ExtractionResult;
import com.haijin.graphics.graphicsapiserver.entity.User;
import com.haijin.graphics.graphicsapiserver.entity.UserFile;
import com.haijin.graphics.graphicsapiserver.service.CoordinateExtractionService;
import com.haijin.graphics.graphicsapiserver.service.UserFileService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@RestController
@RequestMapping("/api/file")
public class FileUploadController {

    private static final String BASE_DIR = "D:/graphics_uploads/";
    private static final String MODEL_SUBDIR = "models/";
    private static final String COORDINATE_SUBDIR = "coordinates/";

    private static final Set<String> MODEL_EXTENSIONS = Set.of("gltf", "glb", "obj", "mtl");
    private static final Set<String> COORDINATE_EXTENSIONS = Set.of("svg", "json", "csv", "txt");

    private final UserFileService userFileService;
    private final CoordinateExtractionService extractionService;

    public FileUploadController(UserFileService userFileService, CoordinateExtractionService extractionService) {
        this.userFileService = userFileService;
        this.extractionService = extractionService;
    }

    private Long getUserId(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null) return null;
        User user = (User) session.getAttribute("user");
        return user != null ? user.getId() : null;
    }

    private String getSubDir(String extension) {
        if (MODEL_EXTENSIONS.contains(extension)) return MODEL_SUBDIR;
        if (COORDINATE_EXTENSIONS.contains(extension)) return COORDINATE_SUBDIR;
        return "";
    }

    private String ensureDir(String relativePath) {
        File dir = new File(BASE_DIR + relativePath);
        if (!dir.exists()) dir.mkdirs();
        return relativePath;
    }

    @PostMapping("/upload")
    public Result<String> uploadFile(@RequestParam("file") MultipartFile file, HttpServletRequest request) {
        if (file.isEmpty()) {
            return Result.error(400, "上传文件不能为空");
        }

        Long userId = getUserId(request);
        if (userId == null) {
            return Result.error(ResultCode.UNAUTHORIZED);
        }

        try {
            String originalFilename = file.getOriginalFilename();
            String extension = "";
            if (originalFilename != null && originalFilename.contains(".")) {
                extension = originalFilename.substring(originalFilename.lastIndexOf("."));
            }

            String ext = extension.length() > 0 ? extension.substring(1).toLowerCase() : "";
            String subDir = ensureDir(getSubDir(ext));
            String newFilename = UUID.randomUUID().toString().replace("-", "") + extension;
            String relativePath = subDir + newFilename;

            File dest = new File(BASE_DIR + relativePath);
            file.transferTo(dest);

            String fileUrl = "http://localhost:8080/uploads/" + relativePath.replace("\\", "/");

            // Persist upload record
            UserFile userFile = new UserFile();
            userFile.setUserId(userId);
            userFile.setOriginalName(originalFilename);
            userFile.setStoredName(newFilename);
            userFile.setFilePath(dest.getAbsolutePath());
            userFile.setFileSize(file.getSize());
            userFile.setFileType(ext);
            userFileService.saveFile(userFile);

            System.out.println("文件已保存至磁盘: " + dest.getAbsolutePath());
            System.out.println("生成可访问URL: " + fileUrl);

            return Result.success("文件上传成功", fileUrl);

        } catch (IOException e) {
            e.printStackTrace();
            return Result.error(500, "文件保存至磁盘失败：" + e.getMessage());
        }
    }

    @PostMapping("/extract-points")
    public Result<ExtractionResult> extractPoints(@RequestParam("file") MultipartFile file, HttpServletRequest request) {
        Long userId = getUserId(request);
        if (userId == null) {
            return Result.error(ResultCode.UNAUTHORIZED);
        }
        if (file.isEmpty()) {
            return Result.error(400, "上传文件不能为空");
        }

        String originalFilename = file.getOriginalFilename();
        String extension = "";
        if (originalFilename != null && originalFilename.contains(".")) {
            extension = originalFilename.substring(originalFilename.lastIndexOf(".")).toLowerCase();
        }
        if (!extension.matches("\\.(svg|json|csv|txt)")) {
            return Result.error(400, "不支持的文件格式，仅支持 SVG、JSON、CSV、TXT");
        }

        try {
            // Save file to disk
            String newFilename = UUID.randomUUID().toString().replace("-", "") + extension;
            String fileType = extension.substring(1);
            String subDir = ensureDir(getSubDir(fileType));
            String relativePath = subDir + newFilename;
            File dest = new File(BASE_DIR + relativePath);
            file.transferTo(dest);

            // Parse coordinates
            ExtractionResult result = extractionService.extractFromFile(dest, fileType);

            // Persist metadata
            UserFile userFile = new UserFile();
            userFile.setUserId(userId);
            userFile.setOriginalName(originalFilename);
            userFile.setStoredName(newFilename);
            userFile.setFilePath(dest.getAbsolutePath());
            userFile.setFileSize(file.getSize());
            userFile.setFileType(fileType);
            userFileService.saveFile(userFile);

            return Result.success("坐标提取成功", result);
        } catch (IllegalArgumentException e) {
            return Result.error(400, e.getMessage());
        } catch (Exception e) {
            e.printStackTrace();
            return Result.error(500, "坐标提取失败：" + e.getMessage());
        }
    }

    @GetMapping("/list")
    public Result<List<UserFile>> listFiles(
            @RequestParam(value = "types", required = false) String types,
            HttpServletRequest request) {
        Long userId = getUserId(request);
        if (userId == null) {
            return Result.error(ResultCode.UNAUTHORIZED);
        }
        List<UserFile> files;
        if (types != null && !types.isBlank()) {
            List<String> typeList = List.of(types.split(","));
            files = userFileService.listByUserAndTypes(userId, typeList);
        } else {
            files = userFileService.listByUser(userId);
        }
        return Result.success(files);
    }

    @PostMapping("/extract/{id}")
    public Result<ExtractionResult> extractStoredFile(@PathVariable Long id, HttpServletRequest request) {
        Long userId = getUserId(request);
        if (userId == null) {
            return Result.error(ResultCode.UNAUTHORIZED);
        }

        UserFile file = userFileService.getById(id);
        if (file == null || !file.getUserId().equals(userId)) {
            return Result.error(ResultCode.NOT_FOUND);
        }

        File diskFile = new File(file.getFilePath());
        if (!diskFile.exists()) {
            return Result.error(404, "文件已被清理，请重新上传");
        }

        try {
            ExtractionResult result = extractionService.extractFromFile(diskFile, file.getFileType());
            return Result.success("坐标提取成功", result);
        } catch (IllegalArgumentException e) {
            return Result.error(400, e.getMessage());
        } catch (Exception e) {
            e.printStackTrace();
            return Result.error(500, "坐标提取失败：" + e.getMessage());
        }
    }

    @DeleteMapping("/{id}")
    public Result<String> deleteFile(@PathVariable Long id, HttpServletRequest request) {
        Long userId = getUserId(request);
        if (userId == null) {
            return Result.error(ResultCode.UNAUTHORIZED);
        }

        UserFile file = userFileService.getById(id);
        if (file == null || !file.getUserId().equals(userId)) {
            return Result.error(ResultCode.NOT_FOUND);
        }

        // Delete from disk
        File diskFile = new File(file.getFilePath());
        if (diskFile.exists()) {
            diskFile.delete();
        }

        userFileService.deleteById(id, userId);
        return Result.success("删除成功");
    }
}
