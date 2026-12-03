package com.aniket.wms.dto.response;

import com.aniket.wms.domain.enums.Role;

import java.time.Instant;

public record UserResponse(
        Long id,
        String name,
        String email,
        Role role,
        boolean active,
        Instant createdAt,
        Instant updatedAt
) {
}
