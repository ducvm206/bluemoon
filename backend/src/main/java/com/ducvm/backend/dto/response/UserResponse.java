package com.ducvm.backend.dto.response;

import com.ducvm.backend.enums.RoleName;
import com.ducvm.backend.enums.UserStatus;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.OffsetDateTime;
import java.util.UUID;

public record UserResponse(
    @NotNull UUID id,
    @NotNull RoleName role,
    @NotBlank @Email @Size(max = 255) String email,
    @NotBlank @Size(max = 150) String fullName,
    @Size(max = 30) String phone,
    String avatarUrl,
    @NotNull UserStatus status,
    OffsetDateTime emailVerifiedAt,
    OffsetDateTime lastLoginAt,
    @NotNull OffsetDateTime createdAt,
    @NotNull OffsetDateTime updatedAt
) {}
