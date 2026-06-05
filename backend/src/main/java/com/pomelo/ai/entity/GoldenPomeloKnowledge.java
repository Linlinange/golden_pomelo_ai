package com.pomelo.ai.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("golden_pomelo_knowledge")
public class GoldenPomeloKnowledge {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String productCode;
    private String pomeloName;
    private String category;
    private String origin;
    private String specification;
    private String weightRange;
    private String priceRange;
    private String seasonInfo;
    private String tasteDescription;
    private String giftSceneTags;
    private String briefDesc;
    private String storyContent;
    private String imageUrl;
    private String tags;
    private Integer stockStatus;
    private Integer sortOrder;
    private Integer status;
    private Integer viewCount;
    private Integer recCount;

    @TableLogic
    private Integer isDeleted;

    private LocalDateTime createTime;
    private LocalDateTime updateTime;

    @TableField(exist = false)
    private String cultivationProcess;
    @TableField(exist = false)
    private String hakkaCultureRelation;
    @TableField(exist = false)
    private String identificationTips;
    @TableField(exist = false)
    private String preservationMethod;
    @TableField(exist = false)
    private String ediblePairing;
    @TableField(exist = false)
    private String nutritionalValue;
    @TableField(exist = false)
    private BigDecimal scoreRequirementMatch;
    @TableField(exist = false)
    private BigDecimal scoreSceneFit;
    @TableField(exist = false)
    private BigDecimal scoreHakkaFeature;
}