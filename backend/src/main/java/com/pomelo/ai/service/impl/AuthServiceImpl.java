package com.pomelo.ai.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.pomelo.ai.dto.LoginResponse;
import com.pomelo.ai.dto.RegisterRequest;
import com.pomelo.ai.entity.SysUser;
import com.pomelo.ai.mapper.SysUserMapper;
import com.pomelo.ai.service.AuthService;
import com.pomelo.ai.utils.TokenUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final SysUserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final TokenUtils tokenUtils;

    @Override
    public LoginResponse register(RegisterRequest request) {
        LambdaQueryWrapper<SysUser> qw = new LambdaQueryWrapper<>();
        qw.eq(SysUser::getPhone, request.getPhone());
        if (userMapper.selectCount(qw) > 0) {
            throw new RuntimeException("该手机号已注册");
        }

        SysUser user = new SysUser();
        user.setPhone(request.getPhone());
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        user.setNickname(request.getNickname() != null ? request.getNickname() : "金柚爱好者");
        user.setRole("USER");
        user.setStatus(1);
        user.setCreateTime(LocalDateTime.now());
        user.setUpdateTime(LocalDateTime.now());
        userMapper.insert(user);

        String token = tokenUtils.generateToken(user.getId(), "USER");

        return LoginResponse.builder()
                .token(token)
                .userId(user.getId())
                .nickname(user.getNickname())
                .role("USER")
                .isNewUser(true)
                .build();
    }

    @Override
    public LoginResponse login(String phone, String password) {
        LambdaQueryWrapper<SysUser> qw = new LambdaQueryWrapper<>();
        qw.eq(SysUser::getPhone, phone);
        SysUser user = userMapper.selectOne(qw);

        if (user == null || !passwordEncoder.matches(password, user.getPasswordHash())) {
            throw new RuntimeException("手机号或密码错误");
        }
        if (user.getStatus() != null && user.getStatus() == 0) {
            throw new RuntimeException("账号已被禁用");
        }

        user.setUpdateTime(LocalDateTime.now());
        userMapper.updateById(user);

        String role = user.getRole() != null ? user.getRole() : "USER";
        String token = tokenUtils.generateToken(user.getId(), role);

        return LoginResponse.builder()
                .token(token)
                .userId(user.getId())
                .nickname(user.getNickname())
                .role(role)
                .isNewUser(false)
                .build();
    }
}