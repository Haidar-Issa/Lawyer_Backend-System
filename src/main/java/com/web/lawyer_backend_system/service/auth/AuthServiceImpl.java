package com.web.lawyer_backend_system.service.auth;

import com.web.lawyer_backend_system.dto.auth.AuthRequestDto;
import com.web.lawyer_backend_system.dto.auth.AuthResponseDto;
import com.web.lawyer_backend_system.dto.user.UserRequestDto;
import com.web.lawyer_backend_system.entity.User;
import com.web.lawyer_backend_system.enums.UserRole;
import com.web.lawyer_backend_system.exception.BadRequestException;
import com.web.lawyer_backend_system.mapper.user.UserMapper;
import com.web.lawyer_backend_system.repository.UserRepository;
import com.web.lawyer_backend_system.security.SecurityUser;
import com.web.lawyer_backend_system.security.jwt.JwtService;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {
    private final UserRepository userRepository;
    private final UserMapper userMapper;
    private final BCryptPasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    @Override
    public AuthResponseDto register(UserRequestDto request, HttpServletResponse response) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new BadRequestException("Email already exists");
        }

        User user = userMapper.toUserEntity(request);
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setRole(UserRole.USER);
        user.setActive(true);

        User savedUser = userRepository.saveAndFlush(user);
        ResponseCookie jwtCookie = jwtService.generateJwtCookie(new SecurityUser(savedUser));
        response.addHeader(HttpHeaders.SET_COOKIE, jwtCookie.toString());

        return AuthResponseDto.builder()
                .token(jwtCookie.getValue())
                .userId(savedUser.getUserId())
                .fullName(savedUser.getFullName())
                .email(savedUser.getEmail())
                .role(savedUser.getRole().name())
                .message("User registered successfully")
                .build();
    }

    @Override
    public AuthResponseDto login(AuthRequestDto request, HttpServletResponse response) {
        String usernameOrEmail = request.getUsernameOrEmail();
        if (usernameOrEmail == null || usernameOrEmail.isBlank()) {
            throw new BadRequestException("Username or email is required");
        }

        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(usernameOrEmail, request.getPassword())
        );
        SecurityContextHolder.getContext().setAuthentication(authentication);

        UserDetails userDetails = (UserDetails) authentication.getPrincipal();
        if (userDetails == null) {
            throw new UsernameNotFoundException("Authenticated principal is missing");
        }

        User user = userRepository.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new UsernameNotFoundException("User not found with email: " + userDetails.getUsername()));

        ResponseCookie jwtCookie = jwtService.generateJwtCookie(userDetails);
        response.addHeader(HttpHeaders.SET_COOKIE, jwtCookie.toString());

        return AuthResponseDto.builder()
                .token(jwtCookie.getValue())
                .userId(user.getUserId())
                .fullName(user.getFullName())
                .email(user.getEmail())
                .role(user.getRole().name())
                .message("Login successful")
                .build();
    }
}
