package com.pomelo.ai.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

/** 场景导购返回 VO */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SceneRecommendVO {

    private String sceneId;
    private String sceneName;
    private List<SceneProductItem> products;
    private boolean fromCache;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SceneProductItem {
        private Long productId;
        private String productName;
        private String category;
        private String origin;
        private String priceRange;
        private String imageUrl;
        private String tags;
        private String briefDesc;

        /** AI 匹配分数 */
        private BigDecimal score;

        /** AI 推荐理由 */
        private String reason;

        /** 溯源二维码链接 */
        private String traceabilityQrUrl;

        /** 功效标签 */
        private List<String> effects;

        /** 文化标签 */
        private List<String> cultures;
    }
}
