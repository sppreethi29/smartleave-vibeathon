package com.smartleave.backend.dto;

import com.smartleave.backend.model.Role;

public record AuthResponse(
        String accessToken,
        String tokenType,
        long expiresInSeconds,
        Long employeeId,
        String email,
        Role role
) {
}
