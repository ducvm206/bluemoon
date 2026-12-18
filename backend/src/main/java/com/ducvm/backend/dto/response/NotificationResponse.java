package com.ducvm.backend.dto.response;

import com.ducvm.backend.enums.NotificationType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.OffsetDateTime;
import java.util.UUID;

public record NotificationResponse(
    @NotNull UUID id,
    @NotBlank @Size(max = 200) String title,
    @NotBlank String message,
    @NotNull NotificationType type,
    boolean read,
    OffsetDateTime readAt,
    @NotNull OffsetDateTime createdAt
) {}
