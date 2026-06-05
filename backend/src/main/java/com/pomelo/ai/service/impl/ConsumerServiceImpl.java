package com.pomelo.ai.service.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.pomelo.ai.dto.SceneRecommendVO;
import com.pomelo.ai.entity.GoldenPomeloKnowledge;
import com.pomelo.ai.entity.ProductTraceability;
import com.pomelo.ai.mapper.PomeloKnowledgeMapper;
import com.pomelo.ai.mapper.ProductTraceabilityMapper;
import com.pomelo.ai.service.ConsumerService;
import com.pomelo.ai.utils.AiServiceClient;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 消费者端 — 场景导购推荐 实现。
 *
 * 流程：
 * 1. 查 Redis 缓存 KEY=scene:${sceneId}:products
 * 2. 未命中 → 调 AI 推荐服务 → 查询 MySQL 产品详情 → 关联溯源
 * 3. 组装 VO → 写入 Redis 缓存 → 返回
 */
@Slf4j
@Service
public class ConsumerServiceImpl implements ConsumerService {

    private final PomeloKnowledgeMapper productMapper;
    private final ProductTraceabilityMapper traceabilityMapper;
    private final AiServiceClient aiClient;
    private final ObjectMapper objectMapper;

    /** Redis 模板（Redis 不可用时为 null，降级无缓存模式） */
    private RedisTemplate<String, Object> redisTemplate;

    public ConsumerServiceImpl(
            PomeloKnowledgeMapper productMapper,
            ProductTraceabilityMapper traceabilityMapper,
            AiServiceClient aiClient,
            ObjectMapper objectMapper,
            @Autowired(required = false) RedisTemplate<String, Object> redisTemplate) {
        this.productMapper = productMapper;
        this.traceabilityMapper = traceabilityMapper;
        this.aiClient = aiClient;
        this.objectMapper = objectMapper;
        this.redisTemplate = redisTemplate;
    }

    @Value("${pomelo.recommend.cache-ttl:1800}")
    private int cacheTtl;

    /** 场景 ID → 场景中文名映射 */
    private static final Map<String, String> SCENE_MAP = Map.of(
            "autumn_health", "秋季养生",
            "gift", "送礼",
            "family", "家庭自用",
            "business", "商务送礼",
            "festival", "节日团圆"
    );

    /** 场景 → AI 推荐 userId 映射（冷启动用户使用固定 ID 获取全量推荐） */
    private static final long COLD_START_USER_ID = 0L;

    @Override
    public SceneRecommendVO recommendByScene(String sceneId, Long userId) {
        String sceneName = SCENE_MAP.getOrDefault(sceneId, sceneId);
        String cacheKey = "scene:" + sceneId + ":products";

        // ── Step 1: 查 Redis 缓存 ──
        List<SceneRecommendVO.SceneProductItem> cached = getFromCache(cacheKey);
        if (cached != null) {
            log.info("[Consumer] 场景缓存命中: scene={}, count={}", sceneId, cached.size());
            return SceneRecommendVO.builder()
                    .sceneId(sceneId)
                    .sceneName(sceneName)
                    .products(cached)
                    .fromCache(true)
                    .build();
        }

        // ── Step 2: 调 AI 推荐服务 ──
        long targetUserId = (userId != null && userId > 0) ? userId : COLD_START_USER_ID;
        List<AiServiceClient.RecommendResult> recommendResults = aiClient.fetchRecommendations(targetUserId, 12);

        if (recommendResults.isEmpty()) {
            log.warn("[Consumer] AI 推荐无结果，回退 MySQL 热门产品: scene={}", sceneId);
            return buildFallback(sceneId, sceneName);
        }

        // ── Step 3: 查询 MySQL 产品详情并组装 ──
        List<SceneRecommendVO.SceneProductItem> products = new ArrayList<>();

        for (AiServiceClient.RecommendResult rec : recommendResults) {
            GoldenPomeloKnowledge product = productMapper.selectById(rec.getProductId());
            if (product == null || product.getStatus() == 0) {
                // 尝试通过 product_code 或名称匹配
                continue;
            }

            // 关联溯源信息
            String qrUrl = lookupTraceabilityQr(product.getId(), product.getProductCode());

            // 解析标签为列表
            List<String> effects = parseTagList(product.getTags(), "功效");
            List<String> cultures = parseTagList(product.getTags(), "文化");

            String reason = rec.getExplanationPaths() != null && !rec.getExplanationPaths().isEmpty()
                    ? String.join("；", rec.getExplanationPaths())
                    : sceneName + "热门推荐";

            SceneRecommendVO.SceneProductItem item = SceneRecommendVO.SceneProductItem.builder()
                    .productId(product.getId())
                    .productName(product.getPomeloName())
                    .category(product.getCategory())
                    .origin(product.getOrigin())
                    .priceRange(product.getPriceRange())
                    .imageUrl(product.getImageUrl())
                    .tags(product.getTags())
                    .briefDesc(product.getBriefDesc())
                    .score(BigDecimal.valueOf(rec.getScore()))
                    .reason(reason)
                    .traceabilityQrUrl(qrUrl)
                    .effects(effects)
                    .cultures(cultures)
                    .build();
            products.add(item);
        }

        if (products.isEmpty()) {
            log.warn("[Consumer] 产品详情查询无结果，回退热门: scene={}", sceneId);
            return buildFallback(sceneId, sceneName);
        }

        // ── Step 4: 写入缓存 ──
        saveToCache(cacheKey, products);

        log.info("[Consumer] 场景推荐完成: scene={}, count={}", sceneId, products.size());
        return SceneRecommendVO.builder()
                .sceneId(sceneId)
                .sceneName(sceneName)
                .products(products)
                .fromCache(false)
                .build();
    }

    /** 缓存读取（Redis 可用时） */
    @SuppressWarnings("unchecked")
    private List<SceneRecommendVO.SceneProductItem> getFromCache(String key) {
        if (redisTemplate == null) return null;
        try {
            Object cached = redisTemplate.opsForValue().get(key);
            if (cached instanceof List<?> list) {
                return (List<SceneRecommendVO.SceneProductItem>) list;
            }
            if (cached instanceof String json) {
                return objectMapper.readValue(json,
                        new TypeReference<List<SceneRecommendVO.SceneProductItem>>() {});
            }
        } catch (Exception e) {
            log.warn("[Consumer] 缓存反序列化失败: {}", e.getMessage());
        }
        return null;
    }

    /** 缓存写入 */
    private void saveToCache(String key, List<SceneRecommendVO.SceneProductItem> products) {
        if (redisTemplate == null) return;
        try {
            redisTemplate.opsForValue().set(key, products, Duration.ofSeconds(cacheTtl));
        } catch (Exception e) {
            log.warn("[Consumer] 缓存写入失败: {}", e.getMessage());
        }
    }

    /** 查询产品溯源二维码 */
    private String lookupTraceabilityQr(Long productId, String productCode) {
        try {
            ProductTraceability trace = traceabilityMapper.findByProductId(productId);
            if (trace != null && trace.getQrCodeUrl() != null) {
                return trace.getQrCodeUrl();
            }
            if (productCode != null) {
                trace = traceabilityMapper.findByProductCode(productCode);
                if (trace != null) {
                    return trace.getQrCodeUrl();
                }
            }
        } catch (Exception e) {
            log.warn("[Consumer] 溯源查询失败: productId={}", productId);
        }
        return null;
    }

    /** AI 不可用时回退 MySQL 热门产品 */
    private SceneRecommendVO buildFallback(String sceneId, String sceneName) {
        List<GoldenPomeloKnowledge> hotProducts = productMapper.selectAllActive();
        List<SceneRecommendVO.SceneProductItem> items = hotProducts.stream()
                .limit(6)
                .map(p -> SceneRecommendVO.SceneProductItem.builder()
                        .productId(p.getId())
                        .productName(p.getPomeloName())
                        .category(p.getCategory())
                        .origin(p.getOrigin())
                        .priceRange(p.getPriceRange())
                        .imageUrl(p.getImageUrl())
                        .tags(p.getTags())
                        .briefDesc(p.getBriefDesc())
                        .score(BigDecimal.ZERO)
                        .reason("热门推荐")
                        .traceabilityQrUrl(lookupTraceabilityQr(p.getId(), p.getProductCode()))
                        .build())
                .collect(Collectors.toList());

        log.info("[Consumer] 回退热门产品: scene={}, count={}", sceneId, items.size());
        return SceneRecommendVO.builder()
                .sceneId(sceneId)
                .sceneName(sceneName)
                .products(items)
                .fromCache(false)
                .build();
    }

    private List<String> parseTagList(String tags, String prefix) {
        if (tags == null || tags.isEmpty()) return Collections.emptyList();
        return Arrays.stream(tags.split(","))
                .map(String::trim)
                .filter(t -> t.contains(prefix))
                .collect(Collectors.toList());
    }
}
