package com.pomelo.ai.controller;

import com.pomelo.ai.common.Result;
import com.pomelo.ai.entity.GoldenPomeloKnowledge;
import com.pomelo.ai.mapper.PomeloKnowledgeMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class KnowledgeGraphController {

    private final PomeloKnowledgeMapper productMapper;

    @GetMapping("/knowledge-graph")
    public Result<Map<String, Object>> getGraph() {
        List<GoldenPomeloKnowledge> products = productMapper.selectList(
                new LambdaQueryWrapper<GoldenPomeloKnowledge>()
                        .eq(GoldenPomeloKnowledge::getStatus, 1));

        // Phase 1: collect unique nodes
        Map<String, Map<String, Object>> nodeMap = new LinkedHashMap<>();
        // degree tracking: nodeId -> set of connected nodeIds
        Map<String, Set<String>> connections = new LinkedHashMap<>();

        for (GoldenPomeloKnowledge p : products) {
            String pid = "p-" + p.getId();
            Map<String, Object> detail = new LinkedHashMap<>();
            detail.put("productId", p.getId());
            if (p.getCategory() != null) detail.put("category", p.getCategory());
            if (p.getOrigin() != null) detail.put("origin", p.getOrigin());
            if (p.getPriceRange() != null) detail.put("price", p.getPriceRange());
            if (p.getTasteDescription() != null) detail.put("taste", p.getTasteDescription());
            if (p.getBriefDesc() != null) detail.put("brief", p.getBriefDesc());

            Map<String, Object> pn = new LinkedHashMap<>();
            pn.put("id", pid);
            pn.put("name", ellipsis(p.getPomeloName(), 16));
            pn.put("type", "product");
            pn.put("category", 0);
            pn.put("detail", detail);
            if (p.getImageUrl() != null && !p.getImageUrl().isEmpty()) {
                pn.put("imageUrl", p.getImageUrl());
            }
            nodeMap.put(pid, pn);
            connections.putIfAbsent(pid, new HashSet<>());
        }

        // Phase 2: build edges, collect attribute nodes
        List<Map<String, Object>> edgeList = new ArrayList<>();

        for (GoldenPomeloKnowledge p : products) {
            String pid = "p-" + p.getId();

            link(edgeList, connections, pid, nodeMap, "cat-" + safe(p.getCategory()),
                    safe(p.getCategory()), "category", 1, "品类");

            String origin = safe(p.getOrigin());
            if (!origin.isEmpty()) {
                link(edgeList, connections, pid, nodeMap, "ori-" + origin,
                        origin, "origin", 2, "产地");
            }

            String taste = safe(p.getTasteDescription());
            if (!taste.isEmpty()) {
                link(edgeList, connections, pid, nodeMap, "taste-" + taste,
                        taste, "taste", 3, "口感");
            }

            for (String s : split(safe(p.getGiftSceneTags()))) {
                link(edgeList, connections, pid, nodeMap, "scene-" + s,
                        s, "scene", 4, "场景");
            }

            String price = safe(p.getPriceRange());
            if (!price.isEmpty()) {
                link(edgeList, connections, pid, nodeMap, "price-" + price,
                        price, "price", 5, "价格");
            }

            for (String t : split(safe(p.getTags()))) {
                link(edgeList, connections, pid, nodeMap, "tag-" + t,
                        t, "tag", 6, "标签");
            }
        }

        // Phase 3: calculate degree and set symbolSize
        for (Map.Entry<String, Set<String>> entry : connections.entrySet()) {
            Map<String, Object> node = nodeMap.get(entry.getKey());
            if (node != null) {
                int degree = entry.getValue().size();
                boolean isProduct = "product".equals(node.get("type"));
                int size = isProduct ? Math.min(24 + degree * 3, 54) : Math.min(12 + degree * 2, 30);
                node.put("symbolSize", size);
                node.put("degree", degree);
            }
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("nodes", new ArrayList<>(nodeMap.values()));
        result.put("edges", edgeList);
        return Result.ok(result);
    }

    private void link(List<Map<String, Object>> edges, Map<String, Set<String>> connections,
                      String pid, Map<String, Map<String, Object>> nodeMap,
                      String targetId, String name, String type, int category, String label) {
        if (name.isEmpty()) return;

        Map<String, Object> node = nodeMap.computeIfAbsent(targetId, k -> {
            Map<String, Object> n = new LinkedHashMap<>();
            n.put("id", targetId);
            n.put("name", ellipsis(name, 14));
            n.put("type", type);
            n.put("category", category);
            return n;
        });

        connections.putIfAbsent(targetId, new HashSet<>());
        connections.get(pid).add(targetId);
        connections.get(targetId).add(pid);

        Map<String, Object> e = new LinkedHashMap<>();
        e.put("source", pid);
        e.put("target", targetId);
        e.put("label", label);
        edges.add(e);
    }

    private String safe(String s) { return s == null ? "" : s.trim(); }

    private String ellipsis(String s, int max) {
        if (s == null) return "";
        return s.length() > max ? s.substring(0, max - 1) + "…" : s;
    }

    private List<String> split(String s) {
        if (s.isEmpty()) return List.of();
        return Arrays.stream(s.split("[,，]")).map(String::trim).filter(x -> !x.isEmpty()).collect(Collectors.toList());
    }
}
