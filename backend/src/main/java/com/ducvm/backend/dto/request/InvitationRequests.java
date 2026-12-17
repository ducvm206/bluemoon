package com.ducvm.backend.dto.request;

import com.ducvm.backend.enums.ResidentRelationship;
import jakarta.validation.constraints.NotNull;
import java.time.OffsetDateTime;
import java.util.UUID;

public final class InvitationRequests {
    private InvitationRequests() {}

    public record Create(
        @NotNull UUID apartmentId,
        @NotNull ResidentRelationship relationship,
        boolean primary,
        @NotNull OffsetDateTime expiresAt
    ) {}
}
