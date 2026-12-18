package com.ducvm.backend.service.impl;

import com.ducvm.backend.enums.RoleName;


import com.ducvm.backend.dto.response.InvitationCodeResponse;
import com.ducvm.backend.entity.InvitationCode;
import com.ducvm.backend.exception.ApiException;
import com.ducvm.backend.repository.ApartmentRepository;
import com.ducvm.backend.repository.InvitationCodeRepository;
import com.ducvm.backend.repository.UserRepository;
import com.ducvm.backend.service.InvitationCodeService;
import java.security.SecureRandom;
import java.time.OffsetDateTime;
import java.util.Base64;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class InvitationCodeServiceImpl implements InvitationCodeService {
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private final InvitationCodeRepository invitationCodeRepository;
    private final ApartmentRepository apartmentRepository;
    private final UserRepository userRepository;

    @Override
    public InvitationCodeResponse createInvitation(
        UUID apartmentId,
        com.ducvm.backend.enums.ResidentRelationship relationship,
        boolean primary,
        OffsetDateTime expiresAt,
        UUID createdBy
    ) {
        if (expiresAt == null || !expiresAt.isAfter(OffsetDateTime.now())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invitation expiration must be in the future");
        }
        var apartment = apartmentRepository.findById(apartmentId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Apartment was not found"));
        var creator = userRepository.findById(createdBy)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Creating user was not found"));
        String roleName = creator.getRole().getName();
        if (RoleName.MANAGER.getValue().equals(roleName)
            && (apartment.getBuilding().getManager() == null
                || !apartment.getBuilding().getManager().getId().equals(creator.getId()))) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Apartment is outside the manager's assigned buildings");
        }
        if (!RoleName.ADMIN.getValue().equals(roleName) && !RoleName.MANAGER.getValue().equals(roleName)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Only an administrator or manager can issue invitations");
        }
        if (relationship == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Resident relationship is required");
        }
        InvitationCode invitation = new InvitationCode();
        invitation.setCode(generateCode());
        invitation.setApartment(apartment);
        invitation.setRelationship(relationship.getValue());
        invitation.setPrimary(primary);
        invitation.setExpiresAt(expiresAt);
        invitation.setCreatedBy(creator);
        invitation = invitationCodeRepository.save(invitation);
        return new InvitationCodeResponse(
            invitation.getId(), invitation.getCode(), apartmentId, relationship, primary, expiresAt);
    }

    private static String generateCode() {
        byte[] bytes = new byte[24];
        SECURE_RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
