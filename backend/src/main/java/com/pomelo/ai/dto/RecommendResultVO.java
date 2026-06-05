package com.pomelo.ai.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RecommendResultVO {
    private List<RecommendItem> recommendations;
    private Long recordId;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RecommendItem {
        private Long productId;
        private String productName;
        private String category;
        private String origin;
        private String priceRange;
        private String imageUrl;
        private String tags;
        private String briefDesc;
        private BigDecimal matchScore;
        private String reason;
    }
}