package com.web.lawyer_backend_system.service.auth;

import com.web.lawyer_backend_system.dto.auth.AuthRequestDto;
import com.web.lawyer_backend_system.dto.auth.AuthResponseDto;
import com.web.lawyer_backend_system.dto.user.UserRequestDto;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.ResponseEntity;

public interface AuthService {
    AuthResponseDto register(UserRequestDto request);
    AuthResponseDto login(AuthRequestDto request, HttpServletResponse response);
    void logout(HttpServletRequest request, HttpServletResponse response);
}
