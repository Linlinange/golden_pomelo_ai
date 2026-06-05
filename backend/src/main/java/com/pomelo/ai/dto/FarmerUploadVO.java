package com.pomelo.ai.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/** 农户上传文案生成返回 VO */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FarmerUploadVO {

    private Long recordId;
    private String productName;
    private String imageUrl;
    private String audioUrl;

    /** 3 种风格文案 */
    private GeneratedCopies copies;

    /** 知识图谱标签 */
    private List<String> kgEffects;
    private List<String> kgOrigins;
    private List<String> kgScenes;
    private List<String> kgCultures;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class GeneratedCopies {
        private String rustic;       // 朴实乡土
        private String warmStory;    // 温情故事
        private String professional; // 专业品质
    }
}
