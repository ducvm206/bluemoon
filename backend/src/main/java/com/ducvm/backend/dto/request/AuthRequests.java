package com.ducvm.backend.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class AuthRequests {
    private AuthRequests() {}

    public record RegisterResident(
        @Email @NotBlank @Size(max = 255) String email,
        @NotBlank @Size(min = 8, max = 128) String password,
        @NotBlank String invitationCode,
        @NotBlank @Size(max = 150) String fullName,
        @Size(max = 30) String phone
    ) {}

    public record Login(
        @Email @NotBlank String email,
        @NotBlank String password
    ) {}

    public record RefreshToken(@NotBlank String refreshToken) {}

    public record Logout(@NotBlank String refreshToken) {}

    public record ChangePassword(
        @NotBlank String currentPassword,
        @NotBlank @Size(min = 8, max = 128) String newPassword
    ) {}
}
