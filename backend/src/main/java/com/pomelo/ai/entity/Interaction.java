package com.pomelo.ai.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("interaction")
public class Interaction {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long consumerId;
    private Long productId;

    /** VIEW/FAVORITE/CART/PURCHASE/RATING */
    private String interactionType;

    /** 评分值 1-5（仅RATING类型使用） */
    private Integer interactionValue;

    /** 来源场景：HOME_REC / SEARCH / CATEGORY / DETAIL / QUIZ */
    private String scene;

    /** 会话ID（行为序列分析用） */
    private String sessionId;

    private LocalDateTime createTime;
}
