package com.pomelo.ai.controller;

import com.pomelo.ai.common.Result;
import com.pomelo.ai.dto.TraceabilityVO;
import com.pomelo.ai.service.TraceabilityService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 * 溯源管理接口。
 *
 * 接口:
 *   GET  /api/traceability/product/{productId}  查询产品溯源信息
 *   GET  /api/traceability/code/{productCode}   按编码查询溯源
 *   POST /api/traceability/bind-qr/{productId}  绑定溯源二维码
 *   POST /api/traceability/refresh              手动刷新所有溯源数据
 */
@Slf4j
@RestController
@RequestMapping("/api/traceability")
@RequiredArgsConstructor
public class TraceabilityController {

    private final TraceabilityService traceabilityService;

    /**
     * 按产品 ID 查询溯源信息。
     * 首次查询自动调用模拟农科院 API 并缓存。
     */
    @GetMapping("/product/{productId}")
    public Result<TraceabilityVO> getByProductId(@PathVariable Long productId) {
        try {
            return Result.ok(traceabilityService.getByProductId(productId));
        } catch (IllegalArgumentException e) {
            return Result.fail(404, e.getMessage());
        }
    }

    /**
     * 按产品编码查询溯源信息。
     */
    @GetMapping("/code/{productCode}")
    public Result<TraceabilityVO> getByProductCode(@PathVariable String productCode) {
        try {
            return Result.ok(traceabilityService.getByProductCode(productCode));
        } catch (IllegalArgumentException e) {
            return Result.fail(404, e.getMessage());
        }
    }

    /**
     * 为指定产品绑定溯源二维码（管理员）。
     */
    @PostMapping("/bind-qr/{productId}")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<String> bindQrCode(@PathVariable Long productId) {
        try {
            String qrUrl = traceabilityService.bindQrCode(productId);
            return Result.ok(qrUrl);
        } catch (IllegalArgumentException e) {
            return Result.fail(404, e.getMessage());
        }
    }

    /**
     * 手动触发所有产品的溯源数据刷新（管理员）。
     */
    @PostMapping("/refresh")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<String> refreshAll() {
        int count = traceabilityService.refreshAllTraceability();
        return Result.ok("刷新完成，共 " + count + " 条记录");
    }
}
