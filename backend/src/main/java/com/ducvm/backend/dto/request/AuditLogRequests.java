package com.ducvm.backend.dto.request;

import java.util.UUID;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;

public final class AuditLogRequests {
    private AuditLogRequests() {}

    public record Search(
        String entityType,
        String entityId,
        UUID userId,
        @Min(0) int page,
        @Min(1) @Max(100) int size
    ) {}
}
