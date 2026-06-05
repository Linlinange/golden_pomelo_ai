package com.pomelo.ai.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.pomelo.ai.common.Result;
import com.pomelo.ai.entity.*;
import com.pomelo.ai.mapper.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.io.File;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Set;

@Slf4j
@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final PomeloKnowledgeMapper productMapper;
    private final QuizQuestionMapper questionMapper;
    private final QuizOptionMapper optionMapper;
    private final SysConfigMapper configMapper;
    private final RecommendRecordMapper recordMapper;

    public AdminController(PomeloKnowledgeMapper productMapper, QuizQuestionMapper questionMapper,
                           QuizOptionMapper optionMapper, SysConfigMapper configMapper,
                           RecommendRecordMapper recordMapper) {
        this.productMapper = productMapper;
        this.questionMapper = questionMapper;
        this.optionMapper = optionMapper;
        this.configMapper = configMapper;
        this.recordMapper = recordMapper;
    }

    // ==================== Products ====================

    @GetMapping("/products")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<List<GoldenPomeloKnowledge>> listProducts() {
        LambdaQueryWrapper<GoldenPomeloKnowledge> qw = new LambdaQueryWrapper<>();
        qw.orderByDesc(GoldenPomeloKnowledge::getSortOrder);
        return Result.ok(productMapper.selectList(qw));
    }

    @PostMapping("/products")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<GoldenPomeloKnowledge> createProduct(@RequestBody GoldenPomeloKnowledge product) {
        product.setCreateTime(LocalDateTime.now());
        product.setUpdateTime(LocalDateTime.now());
        if (product.getStatus() == null) product.setStatus(1);
        productMapper.insert(product);
        log.info("Created product: id={}, name={}", product.getId(), product.getPomeloName());
        return Result.ok(product);
    }

    @PutMapping("/products/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<GoldenPomeloKnowledge> updateProduct(@PathVariable Long id,
                                                        @RequestBody GoldenPomeloKnowledge product) {
        GoldenPomeloKnowledge exist = productMapper.selectById(id);
        if (exist == null) return Result.fail(404, "产品不存在");

        // Merge: copy non-null fields from request, preserve existing values for nulls
        if (product.getProductCode() != null) exist.setProductCode(product.getProductCode());
        if (product.getPomeloName() != null) exist.setPomeloName(product.getPomeloName());
        if (product.getCategory() != null) exist.setCategory(product.getCategory());
        if (product.getOrigin() != null) exist.setOrigin(product.getOrigin());
        if (product.getSpecification() != null) exist.setSpecification(product.getSpecification());
        if (product.getWeightRange() != null) exist.setWeightRange(product.getWeightRange());
        if (product.getPriceRange() != null) exist.setPriceRange(product.getPriceRange());
        if (product.getSeasonInfo() != null) exist.setSeasonInfo(product.getSeasonInfo());
        if (product.getTasteDescription() != null) exist.setTasteDescription(product.getTasteDescription());
        if (product.getGiftSceneTags() != null) exist.setGiftSceneTags(product.getGiftSceneTags());
        if (product.getBriefDesc() != null) exist.setBriefDesc(product.getBriefDesc());
        if (product.getStoryContent() != null) exist.setStoryContent(product.getStoryContent());
        if (product.getImageUrl() != null) exist.setImageUrl(product.getImageUrl());
        if (product.getTags() != null) exist.setTags(product.getTags());
        if (product.getStockStatus() != null) exist.setStockStatus(product.getStockStatus());
        if (product.getSortOrder() != null) exist.setSortOrder(product.getSortOrder());
        if (product.getStatus() != null) exist.setStatus(product.getStatus());
        exist.setUpdateTime(LocalDateTime.now());
        productMapper.updateById(exist);
        return Result.ok(productMapper.selectById(id));
    }

    @DeleteMapping("/products/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Void> deleteProduct(@PathVariable Long id) {
        productMapper.deleteById(id);
        log.info("Deleted product: id={}", id);
        return Result.ok();
    }

    // ==================== Quiz Questions ====================

    @GetMapping("/quiz/questions")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<List<QuizQuestion>> listQuestions() {
        LambdaQueryWrapper<QuizQuestion> qw = new LambdaQueryWrapper<>();
        qw.orderByAsc(QuizQuestion::getSortOrder);
        return Result.ok(questionMapper.selectList(qw));
    }

    @PostMapping("/quiz/questions")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<QuizQuestion> createQuestion(@RequestBody QuizQuestion question) {
        question.setCreateTime(LocalDateTime.now());
        question.setUpdateTime(LocalDateTime.now());
        if (question.getStatus() == null) question.setStatus(1);
        questionMapper.insert(question);
        return Result.ok(question);
    }

    @PutMapping("/quiz/questions/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<QuizQuestion> updateQuestion(@PathVariable Long id,
                                                @RequestBody QuizQuestion question) {
        question.setId(id);
        question.setUpdateTime(LocalDateTime.now());
        questionMapper.updateById(question);
        return Result.ok(questionMapper.selectById(id));
    }

    @DeleteMapping("/quiz/questions/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Void> deleteQuestion(@PathVariable Long id) {
        questionMapper.deleteById(id);
        return Result.ok();
    }

    // ==================== Quiz Options ====================

    @GetMapping("/quiz/questions/{qid}/options")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<List<QuizOption>> listOptions(@PathVariable Long qid) {
        LambdaQueryWrapper<QuizOption> qw = new LambdaQueryWrapper<>();
        qw.eq(QuizOption::getQuestionId, qid);
        qw.orderByAsc(QuizOption::getSortOrder);
        return Result.ok(optionMapper.selectList(qw));
    }

    @PostMapping("/quiz/options")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<QuizOption> createOption(@RequestBody QuizOption option) {
        option.setCreateTime(LocalDateTime.now());
        optionMapper.insert(option);
        return Result.ok(option);
    }

    @PutMapping("/quiz/options/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<QuizOption> updateOption(@PathVariable Long id,
                                            @RequestBody QuizOption option) {
        option.setId(id);
        optionMapper.updateById(option);
        return Result.ok(optionMapper.selectById(id));
    }

    @DeleteMapping("/quiz/options/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Void> deleteOption(@PathVariable Long id) {
        optionMapper.deleteById(id);
        return Result.ok();
    }

    // ==================== Config ====================

    @GetMapping("/config")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<List<SysConfig>> listConfig() {
        return Result.ok(configMapper.selectList(null));
    }

    @PutMapping("/config/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<SysConfig> updateConfig(@PathVariable Long id,
                                           @RequestBody SysConfig config) {
        config.setId(id);
        config.setUpdateTime(LocalDateTime.now());
        configMapper.updateById(config);
        return Result.ok(configMapper.selectById(id));
    }

    // ==================== Records ====================

    @GetMapping("/records")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<List<RecommendRecord>> listRecords() {
        LambdaQueryWrapper<RecommendRecord> qw = new LambdaQueryWrapper<>();
        qw.orderByDesc(RecommendRecord::getCreateTime);
        qw.last("LIMIT 50");
        return Result.ok(recordMapper.selectList(qw));
    }

    // ==================== Seed Reset ====================

    private static final Set<String> SEED_PRODUCT_CODES = Set.of(
        "SZ001", "SZ002", "SZ003",
        "MY001", "MY002", "MY003",
        "JY001", "JY002", "JY003",
        "KD001", "KD002"
    );

    @PostMapping("/reset-seed")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<String> resetSeed() {
        LambdaQueryWrapper<GoldenPomeloKnowledge> qw = new LambdaQueryWrapper<>();
        qw.in(GoldenPomeloKnowledge::getProductCode, SEED_PRODUCT_CODES);
        List<GoldenPomeloKnowledge> seedProducts = productMapper.selectList(qw);

        if (seedProducts.isEmpty()) {
            return Result.ok("没有需要重置的种子数据");
        }

        int count = productMapper.delete(qw);
        log.info("Seed reset: deleted {} products by product_code, uploads/ preserved", count);
        return Result.ok("已重置 " + count + " 条种子数据，重启后端后将自动重新插入。上传文件已保留。");
    }

    // ==================== DB Export ====================

    @GetMapping("/export-db")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<FileSystemResource> exportDatabase() {
        File dbFile = new File("data/golden_pomelo_ai.mv.db");
        if (!dbFile.exists()) {
            return ResponseEntity.notFound().build();
        }

        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"));
        String filename = "golden_pomelo_ai-backup-" + timestamp + ".mv.db";

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(new FileSystemResource(dbFile));
    }
}