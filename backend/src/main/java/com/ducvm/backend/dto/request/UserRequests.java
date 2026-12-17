package com.ducvm.backend.dto.request;

import com.ducvm.backend.enums.RoleName;
import com.ducvm.backend.enums.UserStatus;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;

public final class UserRequests {
    private UserRequests() {}

    public record Create(
        @Email @NotBlank @Size(max = 255) String email,
        @NotBlank @Size(min = 8, max = 128) String password,
        @NotBlank @Size(max = 150) String fullName,
        @Size(max = 30) String phone,
        @NotNull RoleName role
    ) {}

    public record Update(
        @NotBlank @Size(max = 150) String fullName,
        @Size(max = 30) String phone,
        String avatarUrl
    ) {}

    public record UpdateStatus(@NotNull UserStatus status) {}

    public record Search(
        RoleName role,
        UserStatus status,
        @Min(0) int page,
        @Min(1) @Max(100) int size
    ) {}
}
