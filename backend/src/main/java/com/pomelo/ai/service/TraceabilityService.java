package com.pomelo.ai.service;

import com.pomelo.ai.dto.TraceabilityVO;

import java.util.List;

public interface TraceabilityService {

    /**
     * 根据产品 ID 获取溯源信息。
     * 缓存中不存在时，模拟调用农科院溯源 API。
     */
    TraceabilityVO getByProductId(Long productId);

    /**
     * 根据产品编码获取溯源信息。
     */
    TraceabilityVO getByProductCode(String productCode);

    /**
     * 定时任务：刷新所有已绑定产品的溯源信息。
     */
    int refreshAllTraceability();

    /**
     * 为指定产品绑定/生成溯源二维码。
     */
    String bindQrCode(Long productId);
}
