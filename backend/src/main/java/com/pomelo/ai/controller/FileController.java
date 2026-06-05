package com.pomelo.ai.controller;

import com.pomelo.ai.common.Result;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Slf4j
@RestController
@RequestMapping("/api")
public class FileController {

    @Value("${pomelo.upload.dir:uploads}")
    private String uploadDir;

    private static final Set<String> ALLOWED_TYPES = Set.of(
            "image/jpeg", "image/png", "image/webp", "image/jpg", "image/gif", "image/bmp");
    private static final long MAX_SIZE = 5 * 1024 * 1024;

    @PostMapping("/upload")
    public Result<Map<String, String>> upload(@RequestParam("file") MultipartFile file) {
        if (file.isEmpty()) return Result.fail(400, "文件为空");
        if (!ALLOWED_TYPES.contains(file.getContentType())) return Result.fail(400, "仅支持 JPG/PNG/WebP 格式");
        if (file.getSize() > MAX_SIZE) return Result.fail(400, "文件大小不能超过 5MB");

        try {
            String dateDir = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMM"));
            Path dirPath = Paths.get(uploadDir, dateDir);
            Files.createDirectories(dirPath);

            String orig = file.getOriginalFilename();
            String ext = orig != null && orig.contains(".") ? orig.substring(orig.lastIndexOf(".")) : ".jpg";
            String name = UUID.randomUUID().toString().substring(0, 8) + ext;
            file.transferTo(dirPath.resolve(name).toFile());

            String url = "/uploads/" + dateDir + "/" + name;
            Map<String, String> result = new HashMap<>();
            result.put("url", url);
            return Result.ok(result);
        } catch (IOException e) {
            log.error("Upload failed", e);
            return Result.fail(500, "上传失败");
        }
    }
}