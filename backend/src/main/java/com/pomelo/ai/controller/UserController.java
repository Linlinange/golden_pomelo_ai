package com.pomelo.ai.controller;

import com.pomelo.ai.common.Result;
import com.pomelo.ai.mapper.RecommendRecordMapper;
import com.pomelo.ai.entity.RecommendRecord;
import com.pomelo.ai.utils.TokenUtils;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class UserController {

    private final TokenUtils tokenUtils;
    private final RecommendRecordMapper recordMapper;

    @GetMapping("/recommend/history")
    public Result<List<RecommendRecord>> history(@RequestHeader(value = "Authorization", required = false) String auth) {
        Long userId = tokenUtils.getUserId(extractToken(auth));
        if (userId == null) return Result.fail(401, "未登录或Token已过期");
        LambdaQueryWrapper<RecommendRecord> qw = new LambdaQueryWrapper<>();
        qw.eq(RecommendRecord::getUserId, userId)
          .orderByDesc(RecommendRecord::getCreateTime)
          .last("LIMIT 20");
        return Result.ok(recordMapper.selectList(qw));
    }

    private String extractToken(String auth) {
        if (auth != null && auth.startsWith("Bearer ")) return auth.substring(7);
        return auth;
    }
}