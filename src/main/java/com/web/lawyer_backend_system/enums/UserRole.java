package com.web.lawyer_backend_system.enums;

import com.fasterxml.jackson.annotation.JsonCreator;

public enum UserRole {
    ADMIN,
    SENIOR_LAWYER,
    LAWYER,
    LEGAL_ASSISTANT,
    ACCOUNTANT,
    CLIENT,
    USER,
    TRAINER;

    @JsonCreator
    public static UserRole fromString(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        for (UserRole role : UserRole.values()) {
            if (role.name().equalsIgnoreCase(value.trim())) {
                return role;
            }
        }
        throw new IllegalArgumentException("Invalid UserRole value: " + value);
    }
}
