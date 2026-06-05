package com.pomelo.ai.controller;

import com.pomelo.ai.annotation.RateLimiter;
import com.pomelo.ai.common.Result;
import com.pomelo.ai.dto.SceneRecommendVO;
import com.pomelo.ai.service.ConsumerService;
import com.pomelo.ai.utils.TokenUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

/**
 * 消费者端 — 场景导购推荐。
 *
 * 接口:
 *   GET /api/consumer/scene-recommend  按场景获取推荐列表
 */
@Slf4j
@RestController
@RequestMapping("/api/consumer")
@RequiredArgsConstructor
public class ConsumerController {

    private final ConsumerService consumerService;

    /**
     * 场景导购推荐。
     *
     * @param sceneId 场景 ID，如 "autumn_health"（秋季养生）、"gift"（送礼）
     * @return 场景推荐的农产品列表，附带溯源二维码和 AI 推荐理由
     */
    @GetMapping("/scene-recommend")
    @RateLimiter(maxRequests = 30, windowSec = 60,
                 message = "请求过于频繁，请稍后再试")
    public Result<SceneRecommendVO> sceneRecommend(
            @RequestParam("scene_id") String sceneId) {

        if (sceneId == null || sceneId.isBlank()) {
            return Result.fail(400, "scene_id 不能为空");
        }

        Long userId = getCurrentUserId();
        log.info("[Consumer] 场景推荐请求: scene={}, userId={}", sceneId, userId);

        try {
            SceneRecommendVO vo = consumerService.recommendByScene(sceneId, userId);
            return Result.ok(vo);
        } catch (Exception e) {
            log.error("[Consumer] 场景推荐失败", e);
            return Result.fail(500, "推荐服务暂不可用");
        }
    }

    private Long getCurrentUserId() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof Long userId) {
            return userId;
        }
        return null;
    }
}
