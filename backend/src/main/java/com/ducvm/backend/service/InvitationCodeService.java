package com.ducvm.backend.service;

import com.ducvm.backend.dto.response.InvitationCodeResponse;
import com.ducvm.backend.enums.ResidentRelationship;
import java.time.OffsetDateTime;
import java.util.UUID;

public interface InvitationCodeService {
    InvitationCodeResponse createInvitation(
        UUID apartmentId,
        ResidentRelationship relationship,
        boolean primary,
        OffsetDateTime expiresAt,
        UUID createdBy
    );
}
