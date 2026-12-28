package com.web.lawyer_backend_system.controller.auth;

import com.web.lawyer_backend_system.dto.ApiResponse;
import com.web.lawyer_backend_system.dto.auth.AuthRequestDto;
import com.web.lawyer_backend_system.dto.auth.AuthResponseDto;
import com.web.lawyer_backend_system.dto.user.UserRequestDto;
import com.web.lawyer_backend_system.service.auth.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {
    private final AuthService authService;

    @PostMapping("/register")
    public ResponseEntity<ApiResponse<AuthResponseDto>> register(@RequestBody @Valid UserRequestDto request,
                                                                 HttpServletRequest httpServletRequest,
                                                                 HttpServletResponse httpServletResponse) {
        AuthResponseDto response = authService.register(request, httpServletResponse);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.create(HttpStatus.CREATED, "User registered successfully", response, httpServletRequest.getRequestURI()));
    }

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<AuthResponseDto>> login(@RequestBody @Valid AuthRequestDto request,
                                                              HttpServletRequest httpServletRequest,
                                                              HttpServletResponse httpServletResponse) {
        AuthResponseDto response = authService.login(request, httpServletResponse);
        return ResponseEntity.ok(ApiResponse.create(HttpStatus.OK, "Login successful", response, httpServletRequest.getRequestURI()));
    }

    // POST /api/auth/logout is handled by Spring Security LogoutFilter configured in SecurityConfig.
}
