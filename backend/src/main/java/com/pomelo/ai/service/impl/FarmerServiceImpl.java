package com.pomelo.ai.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.pomelo.ai.dto.FarmerUploadVO;
import com.pomelo.ai.entity.FarmerUploadRecord;
import com.pomelo.ai.mapper.FarmerUploadRecordMapper;
import com.pomelo.ai.service.FarmerService;
import com.pomelo.ai.utils.AiServiceClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 农户端 — 上传 → 文案生成 实现。
 *
 * 流程：
 * 1. 将图片/音频写入本地/MinIO 存储
 * 2. 调用文案引擎 AI 服务获取生成文案
 * 3. 保存上传记录到 MySQL
 * 4. 组装 VO 返回
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FarmerServiceImpl implements FarmerService {

    private final FarmerUploadRecordMapper uploadRecordMapper;
    private final AiServiceClient aiClient;
    private final ObjectMapper objectMapper;

    @Value("${pomelo.upload.dir:uploads}")
    private String uploadDir;

    @Override
    @Transactional
    public FarmerUploadVO uploadAndGenerate(Long farmerId,
                                            MultipartFile image,
                                            MultipartFile audio,
                                            String productName) {
        // ── Step 1: 存储文件 ──
        String imageUrl = null;
        String audioUrl = null;

        try {
            if (image != null && !image.isEmpty()) {
                imageUrl = saveFile(image, "images");
            }
            if (audio != null && !audio.isEmpty()) {
                audioUrl = saveFile(audio, "audios");
            }
        } catch (IOException e) {
            log.error("[Farmer] 文件存储失败: {}", e.getMessage());
            throw new RuntimeException("文件上传失败: " + e.getMessage());
        }

        // ── Step 2: 调用文案生成引擎 ──
        byte[] imageBytes = null;
        byte[] audioBytes = null;

        try {
            if (image != null && !image.isEmpty()) {
                imageBytes = image.getBytes();
            }
            if (audio != null && !audio.isEmpty()) {
                audioBytes = audio.getBytes();
            }
        } catch (IOException e) {
            log.error("[Farmer] 读取文件字节失败: {}", e.getMessage());
        }

        AiServiceClient.CopyResult copyResult = aiClient.generateCopy(imageBytes, audioBytes, productName);

        // ── Step 3: 保存记录到 MySQL ──
        FarmerUploadRecord record = new FarmerUploadRecord();
        record.setFarmerId(farmerId);
        record.setProductName(productName);
        record.setImageUrl(imageUrl);
        record.setAudioUrl(audioUrl);

        if (copyResult != null) {
            record.setProductName(copyResult.getProductName());
            try {
                record.setGeneratedCopies(objectMapper.writeValueAsString(Map.of(
                        "朴实乡土", copyResult.getRustic(),
                        "温情故事", copyResult.getWarmStory(),
                        "专业品质", copyResult.getProfessional()
                )));
                record.setKgTags(objectMapper.writeValueAsString(Map.of(
                        "effects", copyResult.getKgEffects(),
                        "origins", copyResult.getKgOrigins(),
                        "scenes", copyResult.getKgScenes(),
                        "cultures", copyResult.getKgCultures()
                )));
            } catch (JsonProcessingException e) {
                log.warn("[Farmer] JSON 序列化失败: {}", e.getMessage());
            }
            record.setStatus(1);
        } else {
            // AI 服务不可用，保存基础记录
            record.setStatus(2);
            record.setErrorMsg("文案引擎服务暂不可用");
        }

        record.setCreateTime(LocalDateTime.now());
        uploadRecordMapper.insert(record);

        // ── Step 4: 组装 VO ──
        FarmerUploadVO.GeneratedCopies copies = FarmerUploadVO.GeneratedCopies.builder().build();
        if (copyResult != null) {
            copies = FarmerUploadVO.GeneratedCopies.builder()
                    .rustic(copyResult.getRustic())
                    .warmStory(copyResult.getWarmStory())
                    .professional(copyResult.getProfessional())
                    .build();
        }

        return FarmerUploadVO.builder()
                .recordId(record.getId())
                .productName(record.getProductName())
                .imageUrl(imageUrl)
                .audioUrl(audioUrl)
                .copies(copies)
                .kgEffects(copyResult != null ? copyResult.getKgEffects() : Collections.emptyList())
                .kgOrigins(copyResult != null ? copyResult.getKgOrigins() : Collections.emptyList())
                .kgScenes(copyResult != null ? copyResult.getKgScenes() : Collections.emptyList())
                .kgCultures(copyResult != null ? copyResult.getKgCultures() : Collections.emptyList())
                .build();
    }

    /** 存储上传文件到本地磁盘（生产环境替换为 MinIO SDK） */
    private String saveFile(MultipartFile file, String subDir) throws IOException {
        String originalName = file.getOriginalFilename();
        String ext = "";
        if (originalName != null && originalName.contains(".")) {
            ext = originalName.substring(originalName.lastIndexOf("."));
        }
        String filename = UUID.randomUUID().toString().replace("-", "") + ext;

        Path targetDir = Paths.get(uploadDir, "farmer", subDir);
        Files.createDirectories(targetDir);
        Path targetPath = targetDir.resolve(filename);
        file.transferTo(targetPath.toFile());

        String relativePath = "/uploads/farmer/" + subDir + "/" + filename;
        log.info("[Farmer] 文件已保存: {}", relativePath);
        return relativePath;
    }
}
