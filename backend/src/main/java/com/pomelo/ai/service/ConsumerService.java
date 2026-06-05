package com.pomelo.ai.service;

import com.pomelo.ai.dto.SceneRecommendVO;

public interface ConsumerService {

    /**
     * 场景导购推荐。
     * 先查 Redis 缓存，未命中则调用 AI 推荐服务 + MySQL 详情组装。
     *
     * @param sceneId 场景 ID（如 "autumn_health"）
     * @param userId  用户 ID（未登录可为 null）
     * @return 场景推荐 VO
     */
    SceneRecommendVO recommendByScene(String sceneId, Long userId);
}
