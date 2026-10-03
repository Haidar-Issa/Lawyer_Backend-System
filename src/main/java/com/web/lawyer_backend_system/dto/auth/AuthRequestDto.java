package com.web.lawyer_backend_system.dto.auth;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class AuthRequestDto {
    private String username;
    private String email;

    @NotBlank(message = "Password cannot be blank")
    private String password;

    public String getUsernameOrEmail() {
        if (username != null && !username.isBlank()) {
            return username;
        }
        return email;
    }
}
