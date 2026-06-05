package com.pomelo.ai.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.pomelo.ai.dto.QuizQuestionVO;
import com.pomelo.ai.dto.QuizSubmitRequest;
import com.pomelo.ai.dto.RecommendResultVO;
import com.pomelo.ai.entity.*;
import com.pomelo.ai.mapper.*;
import com.pomelo.ai.service.QuizService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class QuizServiceImpl implements QuizService {

    private final QuizQuestionMapper questionMapper;
    private final QuizOptionMapper optionMapper;
    private final PomeloKnowledgeMapper productMapper;
    private final RecommendRecordMapper recordMapper;
    private final ObjectMapper objectMapper;

    @Override
    public List<QuizQuestionVO> getQuestions(String platform) {
        LambdaQueryWrapper<QuizQuestion> qw = new LambdaQueryWrapper<>();
        qw.eq(QuizQuestion::getStatus, 1);
        if (platform != null && !platform.isEmpty()) {
            qw.and(w -> w.eq(QuizQuestion::getPlatform, platform).or().eq(QuizQuestion::getPlatform, "BOTH"));
        }
        qw.orderByAsc(QuizQuestion::getSortOrder);

        List<QuizQuestion> questions = questionMapper.selectList(qw);

        return questions.stream().map(q -> {
            LambdaQueryWrapper<QuizOption> oqw = new LambdaQueryWrapper<>();
            oqw.eq(QuizOption::getQuestionId, q.getId());
            oqw.orderByAsc(QuizOption::getSortOrder);
            List<QuizOption> options = optionMapper.selectList(oqw);

            List<QuizQuestionVO.QuizOptionVO> optionVOs = options.stream()
                    .map(o -> QuizQuestionVO.QuizOptionVO.builder()
                            .id(o.getId())
                            .optionText(o.getOptionText())
                            .optionIcon(o.getOptionIcon())
                            .sortOrder(o.getSortOrder())
                            .build())
                    .collect(Collectors.toList());

            return QuizQuestionVO.builder()
                    .id(q.getId())
                    .questionText(q.getQuestionText())
                    .questionType(q.getQuestionType())
                    .sortOrder(q.getSortOrder())
                    .options(optionVOs)
                    .build();
        }).collect(Collectors.toList());
    }

    @Override
    public RecommendResultVO submit(QuizSubmitRequest request) {
        LambdaQueryWrapper<GoldenPomeloKnowledge> pqw = new LambdaQueryWrapper<>();
        pqw.eq(GoldenPomeloKnowledge::getStatus, 1);
        List<GoldenPomeloKnowledge> products = productMapper.selectList(pqw);

        if (products.isEmpty()) {
            throw new RuntimeException("暂无产品数据");
        }

        Map<Long, QuizOption> chosenOptions = new HashMap<>();
        for (QuizSubmitRequest.AnswerItem answer : request.getAnswers()) {
            for (Long optionId : answer.getOptionIds()) {
                QuizOption option = optionMapper.selectById(optionId);
                if (option != null) {
                    chosenOptions.put(optionId, option);
                }
            }
        }

        Map<Long, ProductScore> scores = new HashMap<>();
        for (GoldenPomeloKnowledge product : products) {
            ProductScore ps = new ProductScore();
            ps.product = product;
            ps.totalScore = BigDecimal.ZERO;
            ps.reasons = new ArrayList<>();
            scores.put(product.getId(), ps);
        }

        for (Map.Entry<Long, QuizOption> entry : chosenOptions.entrySet()) {
            QuizOption option = entry.getValue();
            try {
                Map<String, String> attrs = objectMapper.readValue(
                        option.getMappedAttrs(),
                        new TypeReference<Map<String, String>>() {});

                for (GoldenPomeloKnowledge product : products) {
                    ProductScore ps = scores.get(product.getId());
                    BigDecimal addScore = BigDecimal.ZERO;
                    String reasonKeyword = null;

                    // Match category
                    if (attrs.containsKey("category") && product.getCategory() != null
                            && product.getCategory().contains(attrs.get("category"))) {
                        addScore = addScore.add(option.getScoreWeight());
                        reasonKeyword = attrs.get("category");
                    }

                    // Match origin
                    if (attrs.containsKey("origin") && product.getOrigin() != null
                            && product.getOrigin().contains(attrs.get("origin"))) {
                        addScore = addScore.add(option.getScoreWeight());
                        if (reasonKeyword == null) reasonKeyword = attrs.get("origin");
                    }

                    // Match tags
                    if (attrs.containsKey("tags") && product.getTags() != null
                            && product.getTags().contains(attrs.get("tags"))) {
                        addScore = addScore.add(option.getScoreWeight());
                        if (reasonKeyword == null) reasonKeyword = attrs.get("tags");
                    }

                    // Match gift_scene_tags
                    if (attrs.containsKey("gift_scene_tags") && product.getGiftSceneTags() != null
                            && product.getGiftSceneTags().contains(attrs.get("gift_scene_tags"))) {
                        addScore = addScore.add(option.getScoreWeight());
                        if (reasonKeyword == null) reasonKeyword = attrs.get("gift_scene_tags");
                    }

                    // Match price_range
                    if (attrs.containsKey("price_range") && product.getPriceRange() != null
                            && product.getPriceRange().contains(attrs.get("price_range"))) {
                        addScore = addScore.add(option.getScoreWeight());
                        if (reasonKeyword == null) reasonKeyword = attrs.get("price_range");
                    }

                    // Match taste_description
                    if (attrs.containsKey("taste_description") && product.getTasteDescription() != null
                            && product.getTasteDescription().contains(attrs.get("taste_description"))) {
                        addScore = addScore.add(option.getScoreWeight());
                        if (reasonKeyword == null) reasonKeyword = attrs.get("taste_description");
                    }

                    // Match specification
                    if (attrs.containsKey("specification") && product.getSpecification() != null
                            && product.getSpecification().contains(attrs.get("specification"))) {
                        addScore = addScore.add(option.getScoreWeight());
                        if (reasonKeyword == null) reasonKeyword = attrs.get("specification");
                    }

                    ps.totalScore = ps.totalScore.add(addScore);
                    if (reasonKeyword != null) {
                        ps.reasons.add(reasonKeyword);
                    }
                }
            } catch (Exception e) {
                log.warn("Failed to parse mapped_attrs for option {}: {}", option.getId(), e.getMessage());
            }
        }

        List<ProductScore> sorted = scores.values().stream()
                .filter(ps -> ps.totalScore.compareTo(BigDecimal.ZERO) > 0)
                .sorted((a, b) -> b.totalScore.compareTo(a.totalScore))
                .limit(3)
                .collect(Collectors.toList());

        if (sorted.isEmpty()) {
            sorted = products.stream()
                    .sorted((a, b) -> Integer.compare(
                            b.getSortOrder() != null ? b.getSortOrder() : 0,
                            a.getSortOrder() != null ? a.getSortOrder() : 0))
                    .limit(3)
                    .map(p -> {
                        ProductScore ps = new ProductScore();
                        ps.product = p;
                        ps.totalScore = BigDecimal.ZERO;
                        ps.reasons = List.of("综合推荐");
                        return ps;
                    })
                    .collect(Collectors.toList());
        }

        List<RecommendResultVO.RecommendItem> items = sorted.stream().map(ps -> {
            String reason = buildReason(ps);
            return RecommendResultVO.RecommendItem.builder()
                    .productId(ps.product.getId())
                    .productName(ps.product.getPomeloName())
                    .category(ps.product.getCategory())
                    .origin(ps.product.getOrigin())
                    .priceRange(ps.product.getPriceRange())
                    .imageUrl(ps.product.getImageUrl())
                    .tags(ps.product.getTags())
                    .briefDesc(ps.product.getBriefDesc())
                    .matchScore(ps.totalScore.setScale(1, RoundingMode.HALF_UP))
                    .reason(reason)
                    .build();
        }).collect(Collectors.toList());

        RecommendResultVO result = RecommendResultVO.builder()
                .recommendations(items)
                .build();

        try {
            // Build enriched answers with mapped_attrs so the dashboard can parse scene/budget distributions
            List<Map<String, Object>> enrichedAnswers = new ArrayList<>();
            for (QuizSubmitRequest.AnswerItem answer : request.getAnswers()) {
                Map<String, Object> enriched = new LinkedHashMap<>();
                enriched.put("questionId", answer.getQuestionId());
                enriched.put("optionIds", answer.getOptionIds());
                Map<String, String> combinedAttrs = new LinkedHashMap<>();
                for (Long optionId : answer.getOptionIds()) {
                    QuizOption opt = chosenOptions.get(optionId);
                    if (opt != null && opt.getMappedAttrs() != null) {
                        try {
                            Map<String, String> attrs = objectMapper.readValue(
                                    opt.getMappedAttrs(),
                                    new TypeReference<Map<String, String>>() {});
                            combinedAttrs.putAll(attrs);
                        } catch (Exception ignored) {}
                    }
                }
                enriched.put("mapped_attrs", combinedAttrs);
                enrichedAnswers.add(enriched);
            }

            RecommendRecord record = new RecommendRecord();
            record.setUserId(request.getUserId());
            record.setPlatform(request.getPlatform() != null ? request.getPlatform() : "WEB");
            record.setQuizAnswers(objectMapper.writeValueAsString(enrichedAnswers));
            record.setRecommendProductIds(objectMapper.writeValueAsString(
                    items.stream().map(RecommendResultVO.RecommendItem::getProductId).collect(Collectors.toList())));
            record.setCreateTime(LocalDateTime.now());
            recordMapper.insert(record);
            result.setRecordId(record.getId());

            for (RecommendResultVO.RecommendItem item : items) {
                GoldenPomeloKnowledge prod = productMapper.selectById(item.getProductId());
                if (prod != null) {
                    prod.setRecCount((prod.getRecCount() == null ? 0 : prod.getRecCount()) + 1);
                    productMapper.updateById(prod);
                }
            }
        } catch (Exception e) {
            log.error("Failed to save recommend record: {}", e.getMessage());
        }

        return result;
    }

    private String buildReason(ProductScore ps) {
        if (ps.reasons.isEmpty()) return "综合推荐";
        List<String> distinct = ps.reasons.stream().distinct().limit(2).collect(Collectors.toList());
        String[] templates = {"符合您的%s偏好，", "匹配%s需求，", "%s之选，"};
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < distinct.size(); i++) {
            sb.append(String.format(templates[i % templates.length], distinct.get(i)));
        }
        sb.append(ps.product.getPomeloName().length() > 8 ? "值得一试" : "非常合适");
        return sb.toString();
    }

    private static class ProductScore {
        GoldenPomeloKnowledge product;
        BigDecimal totalScore;
        List<String> reasons;
    }
}