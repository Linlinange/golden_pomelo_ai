package com.pomelo.ai.service;

import com.pomelo.ai.dto.LoginResponse;
import com.pomelo.ai.dto.RegisterRequest;

public interface AuthService {
    LoginResponse register(RegisterRequest request);
    LoginResponse login(String phone, String password);
}
