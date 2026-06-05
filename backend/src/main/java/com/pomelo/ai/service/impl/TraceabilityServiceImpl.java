package com.pomelo.ai.service.impl;

import com.pomelo.ai.dto.TraceabilityVO;
import com.pomelo.ai.entity.GoldenPomeloKnowledge;
import com.pomelo.ai.entity.ProductTraceability;
import com.pomelo.ai.mapper.PomeloKnowledgeMapper;
import com.pomelo.ai.mapper.ProductTraceabilityMapper;
import com.pomelo.ai.service.TraceabilityService;
import com.pomelo.ai.utils.AiServiceClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * 溯源服务实现。
 *
 * 功能：
 * 1. 查询已绑定的溯源信息
 * 2. 模拟调用梅州农科院溯源 API 并缓存到 MySQL
 * 3. 定时刷新溯源数据
 * 4. 绑定溯源二维码
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TraceabilityServiceImpl implements TraceabilityService {

    private final ProductTraceabilityMapper traceabilityMapper;
    private final PomeloKnowledgeMapper productMapper;
    private final AiServiceClient aiClient;

    /** 溯源二维码 base URL */
    @Value("${pomelo.traceability.qr-base-url:https://trace.pomelo.com/qr}")
    private String qrBaseUrl;

    @Override
    public TraceabilityVO getByProductId(Long productId) {
        // 先查已有记录
        ProductTraceability trace = traceabilityMapper.findByProductId(productId);
        if (trace != null) {
            return toVO(trace);
        }

        // 未有记录 → 模拟对接农科院 API
        GoldenPomeloKnowledge product = productMapper.selectById(productId);
        if (product == null) {
            throw new IllegalArgumentException("产品不存在: " + productId);
        }

        return fetchAndSave(product);
    }

    @Override
    public TraceabilityVO getByProductCode(String productCode) {
        ProductTraceability trace = traceabilityMapper.findByProductCode(productCode);
        if (trace != null) {
            return toVO(trace);
        }
        throw new IllegalArgumentException("未找到溯源记录: " + productCode);
    }

    @Override
    @Transactional
    public int refreshAllTraceability() {
        List<GoldenPomeloKnowledge> products = productMapper.selectAllActive();
        int count = 0;
        for (GoldenPomeloKnowledge p : products) {
            try {
                // 模拟调用农科院 API 更新
                AiServiceClient.TraceabilityMock mock = aiClient.fetchTraceability(p.getProductCode());

                ProductTraceability trace = traceabilityMapper.findByProductId(p.getId());
                if (trace == null) {
                    trace = new ProductTraceability();
                    trace.setProductId(p.getId());
                    trace.setProductCode(p.getProductCode());
                    trace.setQrCodeUrl(generateQrUrl(p.getProductCode()));
                }

                trace.setCertificationNo(mock.getCertificationNo());
                trace.setInspectionSummary(mock.getInspectionSummary());
                trace.setInspectionDate(mock.getInspectionDate());
                trace.setCultivationLog(mock.getCultivationLog());
                trace.setLogisticsInfo(mock.getLogisticsInfo());
                trace.setDataSource("MOCK");
                trace.setUpdateTime(LocalDateTime.now());

                if (trace.getId() == null) {
                    trace.setCreateTime(LocalDateTime.now());
                    traceabilityMapper.insert(trace);
                } else {
                    traceabilityMapper.updateById(trace);
                }
                count++;
            } catch (Exception e) {
                log.warn("[溯源] 刷新失败: product={}, {}", p.getPomeloName(), e.getMessage());
            }
        }
        log.info("[溯源] 刷新完成: {}/{}", count, products.size());
        return count;
    }

    @Override
    @Transactional
    public String bindQrCode(Long productId) {
        GoldenPomeloKnowledge product = productMapper.selectById(productId);
        if (product == null) {
            throw new IllegalArgumentException("产品不存在: " + productId);
        }

        ProductTraceability trace = traceabilityMapper.findByProductId(productId);
        if (trace == null) {
            trace = new ProductTraceability();
            trace.setProductId(productId);
            trace.setProductCode(product.getProductCode());
            trace.setCreateTime(LocalDateTime.now());
        }

        String qrUrl = generateQrUrl(product.getProductCode());
        trace.setQrCodeUrl(qrUrl);
        trace.setUpdateTime(LocalDateTime.now());

        if (trace.getId() == null) {
            traceabilityMapper.insert(trace);
        } else {
            traceabilityMapper.updateById(trace);
        }

        log.info("[溯源] 二维码绑定完成: productId={}, qrUrl={}", productId, qrUrl);
        return qrUrl;
    }

    // ── 定时任务：每天凌晨 2 点刷新溯源数据 ──

    @Scheduled(cron = "0 0 2 * * ?")
    public void scheduledRefresh() {
        log.info("[溯源] 定时刷新任务开始");
        int count = refreshAllTraceability();
        log.info("[溯源] 定时刷新完成: {} 条", count);
    }

    // ============================================================
    // 内部方法
    // ============================================================

    /** 模拟调用农科院 API 并保存结果 */
    private TraceabilityVO fetchAndSave(GoldenPomeloKnowledge product) {
        AiServiceClient.TraceabilityMock mock = aiClient.fetchTraceability(product.getProductCode());

        ProductTraceability trace = new ProductTraceability();
        trace.setProductId(product.getId());
        trace.setProductCode(product.getProductCode());
        trace.setCertificationNo(mock.getCertificationNo());
        trace.setInspectionSummary(mock.getInspectionSummary());
        trace.setInspectionDate(mock.getInspectionDate());
        trace.setCultivationLog(mock.getCultivationLog());
        trace.setLogisticsInfo(mock.getLogisticsInfo());
        trace.setQrCodeUrl(generateQrUrl(product.getProductCode()));
        trace.setDataSource("MOCK");
        trace.setCreateTime(LocalDateTime.now());
        traceabilityMapper.insert(trace);

        log.info("[溯源] 首次查询并缓存: product={}", product.getPomeloName());
        return toVO(trace);
    }

    /** 生成溯源二维码 URL */
    private String generateQrUrl(String productCode) {
        String token = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
        return qrBaseUrl + "/" + productCode + "?t=" + token;
    }

    /** 实体 → VO */
    private TraceabilityVO toVO(ProductTraceability trace) {
        GoldenPomeloKnowledge product = productMapper.selectById(trace.getProductId());
        return TraceabilityVO.builder()
                .productCode(trace.getProductCode())
                .productName(product != null ? product.getPomeloName() : null)
                .origin(product != null ? product.getOrigin() : null)
                .qrCodeUrl(trace.getQrCodeUrl())
                .certificationNo(trace.getCertificationNo())
                .inspectionSummary(trace.getInspectionSummary())
                .inspectionDate(trace.getInspectionDate())
                .cultivationLog(trace.getCultivationLog())
                .logisticsInfo(trace.getLogisticsInfo())
                .createTime(trace.getCreateTime())
                .build();
    }
}
