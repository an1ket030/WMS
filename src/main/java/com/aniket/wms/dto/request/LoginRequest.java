package com.aniket.wms.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import io.swagger.v3.oas.annotations.media.Schema;

public record LoginRequest(
        @NotBlank(message = "Email is required") @Email(message = "Email must be valid")
        @Size(max = 180, message = "Email must not exceed 180 characters")
        @Schema(example = "admin@wms.local") String email,
        @NotBlank(message = "Password is required")
        String password
) {
}
