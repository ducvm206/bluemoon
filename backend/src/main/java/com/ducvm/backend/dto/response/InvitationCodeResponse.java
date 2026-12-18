package com.ducvm.backend.dto.response;

import com.ducvm.backend.enums.ResidentRelationship;
import jakarta.validation.constraints.NotNull;
import java.time.OffsetDateTime;
import java.util.UUID;

public record InvitationCodeResponse(
    @NotNull UUID id,
    @NotNull String code,
    @NotNull UUID apartmentId,
    @NotNull ResidentRelationship relationship,
    boolean primary,
    @NotNull OffsetDateTime expiresAt
) {}
