package com.pomelo.ai.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/** 产品溯源信息表 */
@Data
@TableName("product_traceability")
public class ProductTraceability {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 关联产品 ID（golden_pomelo_knowledge.id） */
    private Long productId;

    /** 产品编码 */
    private String productCode;

    /** 农科院认证编号 */
    private String certificationNo;

    /** 溯源二维码链接 */
    private String qrCodeUrl;

    /** 检测报告摘要 */
    private String inspectionSummary;

    /** 检测日期 */
    private String inspectionDate;

    /** 种植记录 */
    private String cultivationLog;

    /** 物流追溯 */
    private String logisticsInfo;

    /** 数据来源：MOCK/API */
    private String dataSource;

    @TableLogic
    private Integer isDeleted;

    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
