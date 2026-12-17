package com.ducvm.backend.dto.request;

import com.ducvm.backend.enums.NotificationType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;
import java.util.List;
import java.util.UUID;

public final class NotificationRequests {
    private NotificationRequests() {}

    public record Send(
        @NotEmpty List<@NotNull UUID> recipientUserIds,
        @NotBlank @Size(max = 200) String title,
        @NotBlank String message,
        @NotNull NotificationType type
    ) {}

    public record Search(
        boolean unreadOnly,
        @Min(0) int page,
        @Min(1) @Max(100) int size
    ) {}

    public record MarkRead(@NotNull UUID notificationId) {}
}
