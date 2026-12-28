package com.web.lawyer_backend_system.service.auth;

import com.web.lawyer_backend_system.dto.auth.AuthRequestDto;
import com.web.lawyer_backend_system.dto.auth.AuthResponseDto;
import com.web.lawyer_backend_system.dto.user.UserRequestDto;
import jakarta.servlet.http.HttpServletResponse;

public interface AuthService {
    AuthResponseDto register(UserRequestDto request, HttpServletResponse response);
    AuthResponseDto login(AuthRequestDto request, HttpServletResponse response);
}
