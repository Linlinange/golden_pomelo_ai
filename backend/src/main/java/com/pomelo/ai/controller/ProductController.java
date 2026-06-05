package com.pomelo.ai.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.pomelo.ai.common.Result;
import com.pomelo.ai.entity.GoldenPomeloKnowledge;
import com.pomelo.ai.entity.RecommendRecord;
import com.pomelo.ai.mapper.PomeloKnowledgeMapper;
import com.pomelo.ai.mapper.RecommendRecordMapper;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/products")
public class ProductController {

    private final PomeloKnowledgeMapper productMapper;
    private final RecommendRecordMapper recordMapper;

    public ProductController(PomeloKnowledgeMapper productMapper, RecommendRecordMapper recordMapper) {
        this.productMapper = productMapper;
        this.recordMapper = recordMapper;
    }

    @GetMapping
    public Result<Page<GoldenPomeloKnowledge>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "12") int size,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String sort) {
        LambdaQueryWrapper<GoldenPomeloKnowledge> qw = new LambdaQueryWrapper<>();
        qw.eq(GoldenPomeloKnowledge::getStatus, 1);
        if (category != null && !category.isEmpty()) {
            qw.eq(GoldenPomeloKnowledge::getCategory, category);
        }
        if (keyword != null && !keyword.isEmpty()) {
            qw.like(GoldenPomeloKnowledge::getPomeloName, keyword);
        }
        if ("popular".equals(sort)) {
            qw.orderByDesc(GoldenPomeloKnowledge::getRecCount);
        } else if ("price".equals(sort)) {
            qw.orderByAsc(GoldenPomeloKnowledge::getPriceRange);
        } else if ("newest".equals(sort)) {
            qw.orderByDesc(GoldenPomeloKnowledge::getCreateTime);
        } else {
            qw.orderByDesc(GoldenPomeloKnowledge::getSortOrder);
            qw.orderByDesc(GoldenPomeloKnowledge::getCreateTime);
        }
        Page<GoldenPomeloKnowledge> result = productMapper.selectPage(new Page<>(page, size), qw);
        return Result.ok(result);
    }

    @GetMapping("/{id}")
    public Result<GoldenPomeloKnowledge> detail(@PathVariable Long id) {
        GoldenPomeloKnowledge product = productMapper.selectById(id);
        if (product == null || product.getStatus() == 0) {
            return Result.fail(404, "产品不存在或已下架");
        }
        product.setViewCount((product.getViewCount() == null ? 0 : product.getViewCount()) + 1);
        productMapper.updateById(product);
        return Result.ok(product);
    }

    @GetMapping("/featured")
    public Result<List<GoldenPomeloKnowledge>> featured() {
        LambdaQueryWrapper<GoldenPomeloKnowledge> qw = new LambdaQueryWrapper<>();
        qw.eq(GoldenPomeloKnowledge::getStatus, 1);
        qw.orderByDesc(GoldenPomeloKnowledge::getRecCount);
        qw.last("LIMIT 6");
        return Result.ok(productMapper.selectList(qw));
    }

    @GetMapping("/categories")
    public Result<List<String>> categories() {
        LambdaQueryWrapper<GoldenPomeloKnowledge> qw = new LambdaQueryWrapper<>();
        qw.eq(GoldenPomeloKnowledge::getStatus, 1)
          .isNotNull(GoldenPomeloKnowledge::getCategory)
          .select(GoldenPomeloKnowledge::getCategory);
        List<String> cats = productMapper.selectList(qw).stream()
                .map(GoldenPomeloKnowledge::getCategory)
                .filter(c -> !c.isEmpty())
                .distinct()
                .collect(Collectors.toList());
        return Result.ok(cats);
    }

    @GetMapping("/stats")
    public Result<Map<String, Long>> stats() {
        long productCount = productMapper.selectCount(
                new LambdaQueryWrapper<GoldenPomeloKnowledge>().eq(GoldenPomeloKnowledge::getStatus, 1));
        long recommendCount = recordMapper.selectCount(null);
        Map<String, Long> stats = new HashMap<>();
        stats.put("productCount", productCount);
        stats.put("recommendCount", recommendCount);
        return Result.ok(stats);
    }
}
