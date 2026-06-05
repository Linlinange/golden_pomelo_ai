package com.pomelo.ai.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("product")
public class Product {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 所属农户ID */
    private Long farmerId;

    /** 主品类：金柚/嘉应茶/客都米 */
    private String category;

    /** 子品类：沙田柚/蜜柚/绿茶/红茶/丝苗米 */
    private String subCategory;

    private String name;
    private String briefDesc;
    private String detailDesc;

    /** 现价 */
    private java.math.BigDecimal price;

    /** 原价（划线价） */
    private java.math.BigDecimal originalPrice;

    private String unit;
    private Integer stock;
    private String origin;
    private String season;

    /** JSON格式的图片URL数组 */
    private String imageUrls;

    /** 逗号分隔的标签 */
    private String tags;

    /** 适用场景标签（送礼/自用/商务） */
    private String giftSceneTags;

    /** 口感/风味标签 */
    private String tasteTags;

    private Integer salesVolume;

    /** 评分 1.0-5.0 */
    private java.math.BigDecimal rating;

    /** 上架状态：0-下架 1-上架 */
    private Integer shelfStatus;

    /** 排序权重 */
    private Integer sortOrder;

    @TableLogic
    private Integer isDeleted;

    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
