package com.ducvm.backend.controller;

import com.ducvm.backend.dto.response.ApiResponse;
import com.ducvm.backend.dto.response.InvitationCodeResponse;
import com.ducvm.backend.dto.request.InvitationRequests;
import com.ducvm.backend.service.InvitationCodeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/invitations")
@PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
@RequiredArgsConstructor
public class InvitationController {
    private final InvitationCodeService invitationCodeService;
    private final ControllerSupport controllerSupport;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<InvitationCodeResponse> create(
        @AuthenticationPrincipal Jwt jwt,
        @Valid @RequestBody InvitationRequests.Create request
    ) {
        return ApiResponse.of(201, invitationCodeService.createInvitation(
            request.apartmentId(), request.relationship(), request.primary(), request.expiresAt(),
            controllerSupport.currentUserId(jwt)));
    }
}
