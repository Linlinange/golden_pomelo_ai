package com.pomelo.ai.controller;

import com.pomelo.ai.annotation.RateLimiter;
import com.pomelo.ai.common.Result;
import com.pomelo.ai.dto.FarmerUploadVO;
import com.pomelo.ai.service.FarmerService;
import com.pomelo.ai.utils.TokenUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

/**
 * 农户端 — 农情上传与文案生成。
 *
 * 接口:
 *   POST /api/farmer/upload  上传图片/语音 → 返回营销文案
 */
@Slf4j
@RestController
@RequestMapping("/api/farmer")
@RequiredArgsConstructor
public class FarmerController {

    private final FarmerService farmerService;
    private final TokenUtils tokenUtils;

    /**
     * 农户上传农产品素材并生成营销文案。
     *
     * @param image       农产品图片（可选）
     * @param audio       农户语音描述（可选）
     * @param productName 产品名称（可选）
     * @return 3 种风格文案 + 知识图谱标签
     */
    @PostMapping(value = "/upload", consumes = "multipart/form-data")
    @RateLimiter(maxRequests = 20, windowSec = 60,
                 message = "上传过于频繁，每分钟最多 20 次")
    public Result<FarmerUploadVO> upload(
            @RequestParam(value = "image", required = false) MultipartFile image,
            @RequestParam(value = "audio", required = false) MultipartFile audio,
            @RequestParam(value = "product_name", required = false, defaultValue = "") String productName) {

        if ((image == null || image.isEmpty()) && (audio == null || audio.isEmpty())) {
            return Result.fail(400, "至少需要上传图片或音频文件");
        }

        // 从 JWT 中获取农户 ID
        Long farmerId = getCurrentUserId();
        if (farmerId == null) {
            return Result.fail(401, "请先登录");
        }

        log.info("[Farmer] 上传请求: farmerId={}, image={}, audio={}, productName={}",
                farmerId,
                image != null ? image.getOriginalFilename() : "null",
                audio != null ? audio.getOriginalFilename() : "null",
                productName);

        try {
            FarmerUploadVO vo = farmerService.uploadAndGenerate(farmerId, image, audio, productName);
            return Result.ok(vo);
        } catch (IllegalArgumentException e) {
            return Result.fail(400, e.getMessage());
        } catch (Exception e) {
            log.error("[Farmer] 上传处理失败", e);
            return Result.fail(500, "文案生成失败，请稍后再试");
        }
    }

    /** 从 SecurityContext 获取当前用户 ID */
    private Long getCurrentUserId() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof Long userId) {
            return userId;
        }
        return null;
    }
}
