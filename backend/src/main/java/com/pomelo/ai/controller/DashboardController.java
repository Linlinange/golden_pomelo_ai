package com.pomelo.ai.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.pomelo.ai.common.Result;
import com.pomelo.ai.dto.DashboardVO;
import com.pomelo.ai.entity.*;
import com.pomelo.ai.mapper.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class DashboardController {

    private final PomeloKnowledgeMapper productMapper;
    private final SysUserMapper userMapper;
    private final RecommendRecordMapper recordMapper;

    private static final ObjectMapper objectMapper = new ObjectMapper();

    @GetMapping("/dashboard")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<DashboardVO> dashboard() {
        long productCount = productMapper.selectCount(null);
        long userCount = userMapper.selectCount(
                new LambdaQueryWrapper<SysUser>().eq(SysUser::getStatus, 1));
        long totalRecommendCount = recordMapper.selectCount(null);
        long todayRecommendCount = recordMapper.selectCount(
                new LambdaQueryWrapper<RecommendRecord>()
                        .ge(RecommendRecord::getCreateTime, LocalDate.now().atStartOfDay()));

        DashboardVO.Stats stats = DashboardVO.Stats.builder()
                .productCount(productCount).userCount(userCount)
                .totalRecommendCount(totalRecommendCount).todayRecommendCount(todayRecommendCount)
                .build();

        // Recommend trend - last 30 days
        List<DashboardVO.TrendPoint> trend = new ArrayList<>();
        for (int i = 29; i >= 0; i--) {
            LocalDate day = LocalDate.now().minusDays(i);
            long count = recordMapper.selectCount(
                    new LambdaQueryWrapper<RecommendRecord>()
                            .ge(RecommendRecord::getCreateTime, day.atStartOfDay())
                            .lt(RecommendRecord::getCreateTime, day.plusDays(1).atStartOfDay()));
            trend.add(DashboardVO.TrendPoint.builder()
                    .date(day.format(DateTimeFormatter.ofPattern("MM-dd"))).count(count).build());
        }

        // Product ranking top 6
        List<GoldenPomeloKnowledge> products = productMapper.selectList(
                new LambdaQueryWrapper<GoldenPomeloKnowledge>().eq(GoldenPomeloKnowledge::getStatus, 1));
        List<DashboardVO.ProductRank> ranking = products.stream()
                .map(p -> DashboardVO.ProductRank.builder()
                        .productId(p.getId()).productName(p.getPomeloName())
                        .count(p.getRecCount() != null ? p.getRecCount().longValue() : 0L).build())
                .sorted((a, b) -> Long.compare(b.getCount(), a.getCount()))
                .limit(6).collect(Collectors.toList());

        // Category distribution
        Map<String, Long> catMap = products.stream()
                .collect(Collectors.groupingBy(
                        p -> p.getCategory() != null ? p.getCategory() : "Other",
                        Collectors.counting()));
        List<DashboardVO.CategoryDist> catDist = catMap.entrySet().stream()
                .map(e -> DashboardVO.CategoryDist.builder().category(e.getKey()).count(e.getValue()).build())
                .collect(Collectors.toList());

        // Scene & budget distributions from recent records' quiz_answers JSON
        Map<String, Long> sceneMap = new LinkedHashMap<>();
        Map<String, Long> budgetMap = new LinkedHashMap<>();
        List<RecommendRecord> recordsWithAnswers = recordMapper.selectList(
                new LambdaQueryWrapper<RecommendRecord>()
                        .isNotNull(RecommendRecord::getQuizAnswers)
                        .orderByDesc(RecommendRecord::getCreateTime).last("LIMIT 200"));
        for (RecommendRecord r : recordsWithAnswers) {
            try {
                JsonNode root = objectMapper.readTree(r.getQuizAnswers());
                if (root.isArray()) {
                    for (JsonNode answer : root) {
                        JsonNode attrs = answer.get("mapped_attrs");
                        if (attrs != null) {
                            if (attrs.has("gift_scene_tags")) {
                                String scene = attrs.get("gift_scene_tags").asText();
                                if (scene != null && !scene.isEmpty())
                                    sceneMap.merge(scene, 1L, Long::sum);
                            }
                            if (attrs.has("price_range")) {
                                String budget = attrs.get("price_range").asText();
                                if (budget != null && !budget.isEmpty())
                                    budgetMap.merge(budget, 1L, Long::sum);
                            }
                        }
                    }
                }
            } catch (Exception ignored) {}
        }
        List<DashboardVO.SceneDist> sceneDist = sceneMap.entrySet().stream()
                .map(e -> DashboardVO.SceneDist.builder().scene(e.getKey()).count(e.getValue()).build())
                .collect(Collectors.toList());
        List<DashboardVO.BudgetDist> budgetDist = budgetMap.entrySet().stream()
                .map(e -> DashboardVO.BudgetDist.builder().range(e.getKey()).count(e.getValue()).build())
                .collect(Collectors.toList());

        // Recent records
        List<RecommendRecord> recentRecords = recordMapper.selectList(
                new LambdaQueryWrapper<RecommendRecord>()
                        .orderByDesc(RecommendRecord::getCreateTime).last("LIMIT 10"));
        // Pre-load product name map for filling productNames
        Set<Long> allProductIds = new HashSet<>();
        for (RecommendRecord r : recentRecords) {
            if (r.getRecommendProductIds() != null) {
                for (String idStr : r.getRecommendProductIds().split(",")) {
                    try { allProductIds.add(Long.parseLong(idStr.trim())); } catch (Exception ignored) {}
                }
            }
        }
        Map<Long, String> productNameMap = new HashMap<>();
        if (!allProductIds.isEmpty()) {
            List<GoldenPomeloKnowledge> prods = productMapper.selectBatchIds(allProductIds);
            for (GoldenPomeloKnowledge p : prods) {
                productNameMap.put(p.getId(), p.getPomeloName());
            }
        }
        List<DashboardVO.RecentRecord> recent = recentRecords.stream().map(r -> {
            String phone = "";
            try {
                SysUser u = userMapper.selectById(r.getUserId());
                if (u != null && u.getPhone() != null) {
                    phone = u.getPhone().replaceAll("(\\d{3})\\d{4}(\\d{4})", "$1****$2");
                }
            } catch (Exception ignored) {}
            String names = "";
            if (r.getRecommendProductIds() != null) {
                names = Arrays.stream(r.getRecommendProductIds().split(","))
                        .map(idStr -> {
                            try {
                                Long pid = Long.parseLong(idStr.trim());
                                return productNameMap.getOrDefault(pid, "");
                            } catch (Exception e) { return ""; }
                        })
                        .filter(s -> !s.isEmpty())
                        .collect(Collectors.joining("、"));
            }
            return DashboardVO.RecentRecord.builder()
                    .id(r.getId()).userId(r.getUserId()).phone(phone)
                    .productNames(names)
                    .createTime(r.getCreateTime() != null
                            ? r.getCreateTime().format(DateTimeFormatter.ofPattern("MM-dd HH:mm")) : "")
                    .build();
        }).collect(Collectors.toList());

        return Result.ok(DashboardVO.builder()
                .stats(stats).recommendTrend(trend).productRanking(ranking)
                .categoryDistribution(catDist).sceneDistribution(sceneDist)
                .budgetDistribution(budgetDist).recentRecords(recent).build());
    }
}
