package com.pomelo.ai.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("consumer")
public class Consumer {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String openid;
    private String unionid;
    private String phone;
    private String nickname;
    private String avatarUrl;
    private Integer gender;
    private String ageGroup;
    private String province;
    private String city;
    private String preferenceTags;
    private Integer status;
    private LocalDateTime lastLoginTime;

    @TableLogic
    private Integer isDeleted;

    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
