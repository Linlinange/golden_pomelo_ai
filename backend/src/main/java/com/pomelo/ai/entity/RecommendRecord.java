package com.pomelo.ai.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("recommend_record")
public class RecommendRecord {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private String platform;
    private String quizAnswers;
    private String recommendProductIds;
    private LocalDateTime createTime;
}