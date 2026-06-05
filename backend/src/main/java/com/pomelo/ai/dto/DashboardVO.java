package com.pomelo.ai.dto;

import lombok.Builder;
import lombok.Data;
import java.util.List;

@Data
@Builder
public class DashboardVO {
    private Stats stats;
    private List<TrendPoint> recommendTrend;
    private List<ProductRank> productRanking;
    private List<CategoryDist> categoryDistribution;
    private List<SceneDist> sceneDistribution;
    private List<BudgetDist> budgetDistribution;
    private List<RecentRecord> recentRecords;

    @Data @Builder
    public static class Stats {
        private long productCount;
        private long userCount;
        private long totalRecommendCount;
        private long todayRecommendCount;
    }

    @Data @Builder
    public static class TrendPoint {
        private String date;
        private long count;
    }

    @Data @Builder
    public static class ProductRank {
        private Long productId;
        private String productName;
        private long count;
    }

    @Data @Builder
    public static class CategoryDist {
        private String category;
        private long count;
    }

    @Data @Builder
    public static class SceneDist {
        private String scene;
        private long count;
    }

    @Data @Builder
    public static class BudgetDist {
        private String range;
        private long count;
    }

    @Data @Builder
    public static class RecentRecord {
        private Long id;
        private Long userId;
        private String phone;
        private String productNames;
        private String createTime;
    }
}
