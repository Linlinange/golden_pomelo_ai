package com.pomelo.ai.controller;

import com.pomelo.ai.common.Result;
import com.pomelo.ai.dto.LoginRequest;
import com.pomelo.ai.dto.LoginResponse;
import com.pomelo.ai.dto.RegisterRequest;
import com.pomelo.ai.entity.SysUser;
import com.pomelo.ai.mapper.SysUserMapper;
import com.pomelo.ai.service.AuthService;
import com.pomelo.ai.utils.TokenUtils;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final SysUserMapper userMapper;
    private final TokenUtils tokenUtils;

    public AuthController(AuthService authService, SysUserMapper userMapper, TokenUtils tokenUtils) {
        this.authService = authService;
        this.userMapper = userMapper;
        this.tokenUtils = tokenUtils;
    }

    @PostMapping("/register")
    public Result<LoginResponse> register(@Valid @RequestBody RegisterRequest request) {
        try {
            return Result.ok(authService.register(request));
        } catch (RuntimeException e) {
            return Result.fail(400, e.getMessage());
        }
    }

    @PostMapping("/login")
    public Result<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        try {
            return Result.ok(authService.login(request.getPhone(), request.getPassword()));
        } catch (RuntimeException e) {
            return Result.fail(400, e.getMessage());
        }
    }

    @GetMapping("/profile")
    public Result<SysUser> profile(@RequestHeader(value = "Authorization", required = false) String auth) {
        Long userId = tokenUtils.getUserId(extractToken(auth));
        if (userId == null) return Result.fail(401, "未登录或Token已过期");
        SysUser user = userMapper.selectById(userId);
        if (user == null) return Result.fail(404, "用户不存在");
        user.setPasswordHash(null);
        return Result.ok(user);
    }

    private String extractToken(String auth) {
        if (auth != null && auth.startsWith("Bearer ")) return auth.substring(7);
        return auth;
    }
}
