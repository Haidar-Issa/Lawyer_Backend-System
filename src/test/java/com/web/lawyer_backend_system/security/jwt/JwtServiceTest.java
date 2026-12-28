package com.web.lawyer_backend_system.security.jwt;

import com.web.lawyer_backend_system.entity.User;
import com.web.lawyer_backend_system.enums.UserRole;
import com.web.lawyer_backend_system.security.SecurityUser;
import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseCookie;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Duration;
import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;

class JwtServiceTest {

    private JwtService jwtService;
    private SecurityUser securityUser;

    @BeforeEach
    void setUp() {
        jwtService = new JwtService();
        ReflectionTestUtils.setField(jwtService, "secretKey", "test-only-jwt-secret-key-at-least-32-bytes-long-123456");
        ReflectionTestUtils.setField(jwtService, "expiration", 86_400_000L);
        ReflectionTestUtils.setField(jwtService, "cookieName", "lawyer_auth_token");
        ReflectionTestUtils.setField(jwtService, "cookieSecure", false);

        User user = User.builder()
                .userId("user-1")
                .fullName("Test Lawyer")
                .email("lawyer@example.com")
                .password("encoded-password")
                .role(UserRole.LAWYER)
                .active(true)
                .build();
        securityUser = new SecurityUser(user);
    }

    @Test
    void generateToken_usesFreshIssuedAtAndValidExpiration() {
        long before = System.currentTimeMillis() - 1000;
        String token = jwtService.generateToken(securityUser);
        long after = System.currentTimeMillis() + 1000;

        Claims claims = jwtService.extractAllClaims(token);
        Date issuedAt = claims.getIssuedAt();
        Date expiration = claims.getExpiration();

        assertThat(claims.getSubject()).isEqualTo("lawyer@example.com");
        assertThat(issuedAt.getTime()).isBetween(before, after);
        assertThat(expiration.getTime() - issuedAt.getTime()).isEqualTo(86_400_000L);
        assertThat(jwtService.isTokenValid(token, securityUser)).isTrue();
    }

    @Test
    void generateJwtCookie_setsMaxAgeInSecondsMatchingExpirationMillis() {
        ResponseCookie cookie = jwtService.generateJwtCookie(securityUser);

        assertThat(cookie.getName()).isEqualTo("lawyer_auth_token");
        assertThat(cookie.getMaxAge()).isEqualTo(Duration.ofHours(24));
        assertThat(cookie.isHttpOnly()).isTrue();
        assertThat(cookie.isSecure()).isFalse();
        assertThat(cookie.getPath()).isEqualTo("/api");
    }
}
