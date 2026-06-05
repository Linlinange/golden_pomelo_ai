package com.pomelo.ai.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/** 溯源信息返回 VO */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TraceabilityVO {

    private String productCode;
    private String productName;
    private String origin;
    private String qrCodeUrl;

    /** 农科院认证编号 */
    private String certificationNo;

    /** 检测报告摘要 */
    private String inspectionSummary;

    /** 检测日期 */
    private String inspectionDate;

    /** 种植记录 */
    private String cultivationLog;

    /** 物流追溯 */
    private String logisticsInfo;

    private LocalDateTime createTime;
}
