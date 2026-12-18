package com.ducvm.backend.dto.response;

import com.ducvm.backend.enums.RoleName;
import com.ducvm.backend.enums.UserStatus;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.OffsetDateTime;
import java.util.UUID;

public final class AuthResponses {
    private AuthResponses() {}

    public record Token(
        @NotBlank String tokenType,
        @NotBlank String accessToken,
        @NotBlank String refreshToken,
        @Positive long expiresInSeconds
    ) {}

    public record CurrentUser(
        @NotNull UUID id,
        @NotBlank @Email @Size(max = 255) String email,
        @NotBlank @Size(max = 150) String fullName,
        @NotNull RoleName role,
        @NotNull UserStatus status,
        OffsetDateTime emailVerifiedAt
    ) {}
}
