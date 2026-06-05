package com.pomelo.ai.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("quiz_option")
public class QuizOption {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long questionId;
    private String optionText;
    private String optionIcon;
    private String mappedAttrs;
    private BigDecimal scoreWeight;
    private Integer sortOrder;
    private LocalDateTime createTime;
}