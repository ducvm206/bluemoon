package com.ducvm.backend.dto.response;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;

public record AuditLogResponse(
    @NotNull Long id,
    UUID userId,
    @NotBlank @Size(max = 100) String action,
    @NotBlank @Size(max = 100) String entityType,
    String entityId,
    Map<String, Object> oldValues,
    Map<String, Object> newValues,
    String ipAddress,
    String userAgent,
    @NotNull OffsetDateTime createdAt
) {}
