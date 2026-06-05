package com.pomelo.ai.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.pomelo.ai.common.Result;
import com.pomelo.ai.entity.RecommendRecord;
import com.pomelo.ai.entity.SysUser;
import com.pomelo.ai.mapper.RecommendRecordMapper;
import com.pomelo.ai.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminUserController {

    private final SysUserMapper userMapper;
    private final RecommendRecordMapper recordMapper;

    @GetMapping("/users")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Page<SysUser>> listUsers(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String keyword) {
        LambdaQueryWrapper<SysUser> qw = new LambdaQueryWrapper<>();
        if (keyword != null && !keyword.isEmpty()) {
            qw.like(SysUser::getPhone, keyword);
        }
        qw.orderByDesc(SysUser::getCreateTime);
        Page<SysUser> result = userMapper.selectPage(new Page<>(page, size), qw);
        result.getRecords().forEach(u -> u.setPasswordHash(null));
        return Result.ok(result);
    }

    @GetMapping("/users/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<SysUser> getUser(@PathVariable Long id) {
        SysUser user = userMapper.selectById(id);
        if (user == null) return Result.fail(404, "用户不存在");
        user.setPasswordHash(null);
        return Result.ok(user);
    }

    @PutMapping("/users/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Void> updateUser(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        SysUser user = userMapper.selectById(id);
        if (user == null) return Result.fail(404, "用户不存在");
        if (body.containsKey("status")) {
            user.setStatus(((Number) body.get("status")).intValue());
        }
        userMapper.updateById(user);
        return Result.ok();
    }

    @GetMapping("/records-page")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Page<RecommendRecord>> listRecords(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        LambdaQueryWrapper<RecommendRecord> qw = new LambdaQueryWrapper<>();
        qw.orderByDesc(RecommendRecord::getCreateTime);
        return Result.ok(recordMapper.selectPage(new Page<>(page, size), qw));
    }

    @GetMapping("/records/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<RecommendRecord> getRecord(@PathVariable Long id) {
        return Result.ok(recordMapper.selectById(id));
    }
}
