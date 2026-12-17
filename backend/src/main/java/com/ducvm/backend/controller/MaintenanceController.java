package com.ducvm.backend.controller;

import com.ducvm.backend.dto.request.MaintenanceRequests;
import com.ducvm.backend.dto.response.ApiResponse;
import com.ducvm.backend.dto.response.MaintenanceResponse;
import com.ducvm.backend.dto.response.PageResponse;
import com.ducvm.backend.enums.RoleName;
import com.ducvm.backend.exception.ApiException;
import com.ducvm.backend.service.MaintenanceService;
import com.ducvm.backend.service.ResidentService;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/maintenance-requests")
@PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'RESIDENT')")
@RequiredArgsConstructor
public class MaintenanceController {
    private final MaintenanceService maintenanceService;
    private final ResidentService residentService;
    private final ControllerSupport support;
    private final RequestEntityMapper mapper;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('RESIDENT')")
    public ApiResponse<MaintenanceResponse> create(
        @AuthenticationPrincipal Jwt jwt,
        @Valid @RequestBody MaintenanceRequests.Create request
    ) {
        support.requireApartmentAccess(request.apartmentId(), jwt);
        return ApiResponse.of(201, maintenanceService.submitRequest(
            mapper.toMaintenanceRequest(request, support.currentUserId(jwt))));
    }

    @GetMapping
    public ApiResponse<PageResponse<MaintenanceResponse>> list(
        @AuthenticationPrincipal Jwt jwt,
        @Valid @ModelAttribute MaintenanceRequests.Search search
    ) {
        var actor = support.currentUser(jwt);
        UUID managerId = null;
        UUID residentId = null;
        if (RoleName.MANAGER.getValue().equals(actor.getRole().getName())) {
            managerId = actor.getId();
            if (search.buildingId() != null) support.requireBuildingAccess(search.buildingId(), jwt);
            if (search.apartmentId() != null) support.requireApartmentAccess(search.apartmentId(), jwt);
        } else if (RoleName.RESIDENT.getValue().equals(actor.getRole().getName())) {
            residentId = actor.getId();
            if (search.apartmentId() != null) support.requireApartmentAccess(search.apartmentId(), jwt);
        }
        return ApiResponse.of(200, PageResponse.from(maintenanceService.findRequests(
            search, managerId, residentId, support.pageable(search.page(), search.size()))));
    }

    @GetMapping("/{id}")
    public ApiResponse<MaintenanceResponse> get(
        @AuthenticationPrincipal Jwt jwt,
        @PathVariable UUID id
    ) {
        var request = maintenanceService.findRequest(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Maintenance request was not found"));
        support.requireApartmentAccess(request.apartmentId(), jwt);
        var actor = support.currentUser(jwt);
        if (RoleName.RESIDENT.getValue().equals(actor.getRole().getName())) {
            var resident = residentService.findResidentByUserId(actor.getId()).orElseThrow();
            if (!resident.id().equals(request.residentId())) {
                throw new ApiException(HttpStatus.FORBIDDEN, "Maintenance request belongs to another resident");
            }
        }
        return ApiResponse.of(200, request);
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ApiResponse<MaintenanceResponse> update(
        @AuthenticationPrincipal Jwt jwt,
        @PathVariable UUID id,
        @Valid @RequestBody MaintenanceRequests.Update request
    ) {
        var current = maintenanceService.findRequest(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Maintenance request was not found"));
        support.requireApartmentAccess(current.apartmentId(), jwt);
        return ApiResponse.of(200, maintenanceService.updateRequest(id, mapper.toMaintenanceUpdate(request)));
    }
}
