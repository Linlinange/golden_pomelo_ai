package com.pomelo.ai.utils;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

import java.time.Duration;
import java.util.*;

/**
 * AI 算法服务 HTTP 客户端。
 * 封装对 Python FastAPI 层（推荐 :5000 / 文案 :5001）的调用。
 */
@Slf4j
@Component
public class AiServiceClient {

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    @Value("${pomelo.ai-layer.url:http://127.0.0.1:5000}")
    private String aiLayerBaseUrl;

    @Value("${pomelo.copy-engine.url:http://127.0.0.1:5001}")
    private String copyEngineBaseUrl;

    /** 推荐接口超时 */
    @Value("${pomelo.ai-layer.timeout:10}")
    private int aiTimeout;

    /** 文案生成接口超时（LLM 较慢） */
    @Value("${pomelo.copy-engine.timeout:60}")
    private int copyTimeout;

    /** 最大重试次数 */
    private static final int MAX_RETRIES = 2;

    public AiServiceClient(ObjectMapper objectMapper) {
        this.restTemplate = new RestTemplate();
        this.objectMapper = objectMapper;
    }

    // ============================================================
    // 场景推荐：调用 Flask /api/recommend（端口 5000）
    // ============================================================

    /**
     * 调用 AI 推荐服务获取产品推荐列表。
     *
     * @param userId 用户 ID
     * @param topK   推荐数量
     * @return 推荐结果列表，失败返回空列表
     */
    public List<RecommendResult> fetchRecommendations(Long userId, int topK) {
        String url = aiLayerBaseUrl + "/api/recommend";
        Map<String, Object> body = new HashMap<>();
        body.put("user_id", userId);
        body.put("top_k", topK);

        try {
            JsonNode resp = doPost(url, body, aiTimeout);
            if (resp != null && resp.has("data") && resp.get("data").isArray()) {
                List<RecommendResult> results = new ArrayList<>();
                for (JsonNode item : resp.get("data")) {
                    RecommendResult r = new RecommendResult();
                    r.setProductId(item.path("product_id").asLong());
                    r.setScore((float) item.path("score").asDouble(0));
                    r.setExplanationPaths(objectMapper.convertValue(
                            item.path("explanation_paths"), List.class));
                    results.add(r);
                }
                log.info("[AiClient] 推荐成功: userId={}, count={}", userId, results.size());
                return results;
            }
        } catch (Exception e) {
            log.warn("[AiClient] 推荐接口调用失败: {}", e.getMessage());
        }
        return Collections.emptyList();
    }

    // ============================================================
    // 文案生成：调用 FastAPI /api/generate_copy（端口 5001）
    // ============================================================

    /**
     * 上传图片并调用文案生成引擎。
     *
     * @param imageBytes  图片字节（可选）
     * @param audioBytes  音频字节（可选）
     * @param productName 产品名称（可选）
     * @return 文案生成结果，失败返回 null
     */
    public CopyResult generateCopy(byte[] imageBytes, byte[] audioBytes, String productName) {
        String url = copyEngineBaseUrl + "/api/generate_copy";

        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.MULTIPART_FORM_DATA);

            MultiValueMap<String, Object> parts = new LinkedMultiValueMap<>();

            if (imageBytes != null && imageBytes.length > 0) {
                ByteArrayResource imageResource = new ByteArrayResource(imageBytes) {
                    @Override
                    public String getFilename() {
                        return "upload.jpg";
                    }
                };
                parts.add("image", imageResource);
            }

            if (audioBytes != null && audioBytes.length > 0) {
                ByteArrayResource audioResource = new ByteArrayResource(audioBytes) {
                    @Override
                    public String getFilename() {
                        return "upload.wav";
                    }
                };
                parts.add("audio", audioResource);
            }

            if (productName != null && !productName.isEmpty()) {
                parts.add("product_name", productName);
            }

            HttpEntity<MultiValueMap<String, Object>> entity = new HttpEntity<>(parts, headers);

            ResponseEntity<String> response = restTemplate.exchange(
                    url, HttpMethod.POST, entity, String.class);

            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                return parseCopyResponse(response.getBody());
            }
        } catch (ResourceAccessException e) {
            log.warn("[AiClient] 文案引擎超时（{}s）: {}", copyTimeout, e.getMessage());
        } catch (Exception e) {
            log.warn("[AiClient] 文案引擎调用失败: {}", e.getMessage());
        }
        return null;
    }

    // ============================================================
    // 模拟农科院溯源 API
    // ============================================================

    /**
     * 模拟调用梅州农科院溯源 API。
     * 实际对接时替换为真实 HTTP 调用。
     */
    public TraceabilityMock fetchTraceability(String productCode) {
        log.info("[AiClient] 模拟溯源查询: productCode={}", productCode);

        // 模拟延时 200ms
        try {
            Thread.sleep(200);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        TraceabilityMock mock = new TraceabilityMock();
        mock.setProductCode(productCode);
        mock.setCertificationNo("MZNK-" + productCode + "-2024");
        mock.setInspectionSummary("经梅州市农业科学研究院检测，该产品符合国家绿色食品标准（GB/T 19630-2019），"
                + "农药残留未检出，重金属含量低于国家标准限值30%。");
        mock.setInspectionDate("2024-10-15");
        mock.setCultivationLog("种植过程采用水肥一体化技术，全程无化学农药，使用有机肥。"
                + "2024年3月定植，2024年9月采收，生长期180天。");
        mock.setLogisticsInfo("2024-10-20 产地初加工 → 2024-10-22 梅州分拣中心 → 2024-10-24 出库配送");
        return mock;
    }

    // ============================================================
    // 内部辅助方法
    // ============================================================

    private JsonNode doPost(String url, Object body, int timeoutSec) {
        for (int attempt = 0; attempt < MAX_RETRIES; attempt++) {
            try {
                HttpHeaders headers = new HttpHeaders();
                headers.setContentType(MediaType.APPLICATION_JSON);

                HttpEntity<String> entity = new HttpEntity<>(
                        objectMapper.writeValueAsString(body), headers);

                ResponseEntity<String> response = restTemplate.exchange(
                        url, HttpMethod.POST, entity, String.class);

                if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                    return objectMapper.readTree(response.getBody());
                }
            } catch (ResourceAccessException e) {
                log.warn("[AiClient] 第{}次请求超时: {}", attempt + 1, e.getMessage());
                if (attempt < MAX_RETRIES - 1) {
                    sleep(1000L * (attempt + 1)); // 退避
                }
            } catch (Exception e) {
                log.warn("[AiClient] 第{}次请求失败: {}", attempt + 1, e.getMessage());
                if (attempt < MAX_RETRIES - 1) {
                    sleep(500L);
                }
            }
        }
        return null;
    }

    private CopyResult parseCopyResponse(String json) throws JsonProcessingException {
        JsonNode root = objectMapper.readTree(json);
        CopyResult result = new CopyResult();
        result.setProductName(root.path("data").path("product_name").asText(""));

        JsonNode copies = root.path("data").path("copies");
        if (!copies.isMissingNode()) {
            result.setRustic(copies.path("朴实乡土").asText(""));
            result.setWarmStory(copies.path("温情故事").asText(""));
            result.setProfessional(copies.path("专业品质").asText(""));
        }

        JsonNode kgTags = root.path("data").path("kg_tags");
        if (!kgTags.isMissingNode()) {
            result.setKgEffects(objectMapper.convertValue(kgTags.path("effects"), List.class));
            result.setKgOrigins(objectMapper.convertValue(kgTags.path("origins"), List.class));
            result.setKgScenes(objectMapper.convertValue(kgTags.path("scenes"), List.class));
            result.setKgCultures(objectMapper.convertValue(kgTags.path("cultures"), List.class));
        }

        log.info("[AiClient] 文案解析成功: product={}", result.getProductName());
        return result;
    }

    private void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    // ============================================================
    // 内部模型类
    // ============================================================

    @Data
    public static class RecommendResult {
        private Long productId;
        private float score;
        private List<String> explanationPaths;
    }

    @Data
    public static class CopyResult {
        private String productName;
        private String rustic;
        private String warmStory;
        private String professional;
        private List<String> kgEffects = Collections.emptyList();
        private List<String> kgOrigins = Collections.emptyList();
        private List<String> kgScenes = Collections.emptyList();
        private List<String> kgCultures = Collections.emptyList();
    }

    @Data
    public static class TraceabilityMock {
        private String productCode;
        private String certificationNo;
        private String inspectionSummary;
        private String inspectionDate;
        private String cultivationLog;
        private String logisticsInfo;
    }
}
