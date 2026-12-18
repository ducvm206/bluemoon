package com.ducvm.backend.controller;

import com.ducvm.backend.enums.RoleName;


import com.ducvm.backend.dto.request.ResidentRequests;
import com.ducvm.backend.dto.response.ApiResponse;
import com.ducvm.backend.dto.response.OperationResponse;
import com.ducvm.backend.dto.response.PageResponse;
import com.ducvm.backend.dto.response.ResidentResponses;
import com.ducvm.backend.entity.User;
import com.ducvm.backend.entity.AuditLog;
import com.ducvm.backend.exception.ApiException;
import com.ducvm.backend.repository.ApartmentResidentRepository;
import com.ducvm.backend.service.ResidentService;
import com.ducvm.backend.service.AuditLogService;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/residents")
@PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'RESIDENT')")
@RequiredArgsConstructor
public class ResidentController {
    private final ResidentService residentService;
    private final ControllerSupport support;
    private final RequestEntityMapper mapper;
    private final ApartmentResidentRepository apartmentResidentRepository;
    private final AuditLogService auditLogService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ApiResponse<ResidentResponses.Resident> create(@Valid @RequestBody ResidentRequests.Upsert request) {
        return ApiResponse.of(201, residentService.createResident(mapper.toResident(request)));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ApiResponse<PageResponse<ResidentResponses.Resident>> list(
        @AuthenticationPrincipal Jwt jwt,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size
    ) {
        User actor = support.currentUser(jwt);
        var pageable = support.pageable(page, size);
        var result = RoleName.MANAGER.getValue().equals(actor.getRole().getName())
            ? residentService.findResidentsForManager(actor.getId(), pageable)
            : residentService.findResidents(pageable);
        return ApiResponse.of(200, PageResponse.from(result));
    }

    @GetMapping("/me")
    @PreAuthorize("hasRole('RESIDENT')")
    public ApiResponse<ResidentResponses.Resident> me(@AuthenticationPrincipal Jwt jwt) {
        UUID userId = support.currentUserId(jwt);
        return ApiResponse.of(200, residentService.findResidentByUserId(userId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Resident profile was not found")));
    }

    @GetMapping("/{id}")
    public ApiResponse<ResidentResponses.Resident> get(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        support.requireResidentAccess(id, jwt);
        return ApiResponse.of(200, residentService.findResident(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Resident was not found")));
    }

    @PutMapping("/{id}")
    public ApiResponse<ResidentResponses.Resident> update(
        @AuthenticationPrincipal Jwt jwt,
        @PathVariable UUID id,
        @Valid @RequestBody ResidentRequests.Upsert request
    ) {
        support.requireResidentAccess(id, jwt);
        User actor = support.currentUser(jwt);
        ResidentRequests.Upsert safeRequest = RoleName.RESIDENT.getValue().equals(actor.getRole().getName())
            ? new ResidentRequests.Upsert(actor.getId(), request.fullName(), request.phone(), request.email(),
                request.identityNumber(), request.dateOfBirth(), request.emergencyContactName(), request.emergencyContactPhone())
            : request;
        return ApiResponse.of(200, residentService.updateResident(id, mapper.toResident(safeRequest)));
    }

    @PutMapping("/me")
    @PreAuthorize("hasRole('RESIDENT')")
    public ApiResponse<ResidentResponses.Resident> updateMe(
        @AuthenticationPrincipal Jwt jwt,
        @Valid @RequestBody ResidentRequests.Upsert request
    ) {
        UUID userId = support.currentUserId(jwt);
        var resident = residentService.findResidentByUserId(userId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Resident profile was not found"));
        var safeRequest = new ResidentRequests.Upsert(userId, request.fullName(), request.phone(), request.email(),
            request.identityNumber(), request.dateOfBirth(), request.emergencyContactName(), request.emergencyContactPhone());
        return ApiResponse.of(200, residentService.updateResident(resident.id(), mapper.toResident(safeRequest)));
    }

    @PostMapping("/{id}/apartments")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ApiResponse<ResidentResponses.ApartmentLink> linkApartment(
        @AuthenticationPrincipal Jwt jwt,
        @PathVariable UUID id,
        @Valid @RequestBody ResidentRequests.LinkToApartment request
    ) {
        support.requireApartmentAccess(request.apartmentId(), jwt);
        return ApiResponse.of(201, residentService.linkResidentToApartment(
            id, request.apartmentId(), request.relationship(), request.primary(), request.startDate()));
    }

    @PatchMapping("/apartment-residencies/{linkId}/end")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ApiResponse<ResidentResponses.ApartmentLink> endResidency(
        @AuthenticationPrincipal Jwt jwt,
        @PathVariable UUID linkId,
        @Valid @RequestBody ResidentRequests.EndResidency request
    ) {
        var link = apartmentResidentRepository.findById(linkId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Apartment residency was not found"));
        support.requireResidentAccess(link.getResident().getId(), jwt);
        support.requireApartmentAccess(link.getApartment().getId(), jwt);
        return ApiResponse.of(200, residentService.endApartmentResidency(linkId, request.endDate()));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ApiResponse<OperationResponse> delete(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        support.requireResidentAccess(id, jwt);
        var before = residentService.findResident(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Resident was not found"));
        var result = residentService.deleteResident(id);
        AuditLog log = new AuditLog();
        log.setUser(support.currentUser(jwt));
        log.setAction("DELETE_RESIDENT");
        log.setEntityType(RoleName.RESIDENT.getValue());
        log.setEntityId(id.toString());
        log.setOldValues(java.util.Map.of("fullName", before.fullName()));
        auditLogService.record(log);
        return ApiResponse.of(200, result);
    }
}
