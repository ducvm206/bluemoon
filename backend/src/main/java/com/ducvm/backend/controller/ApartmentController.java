package com.ducvm.backend.controller;

import com.ducvm.backend.dto.request.ApartmentRequests;
import com.ducvm.backend.dto.response.ApiResponse;
import com.ducvm.backend.dto.response.ApartmentResponse;
import com.ducvm.backend.dto.response.OperationResponse;
import com.ducvm.backend.dto.response.PageResponse;
import com.ducvm.backend.enums.RoleName;
import com.ducvm.backend.exception.ApiException;
import com.ducvm.backend.service.ApartmentService;
import com.ducvm.backend.service.ResidentService;
import jakarta.validation.Valid;
import java.util.Comparator;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/apartments")
@PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'RESIDENT')")
@RequiredArgsConstructor
public class ApartmentController {
    private final ApartmentService apartmentService;
    private final ResidentService residentService;
    private final ControllerSupport support;
    private final RequestEntityMapper mapper;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ApiResponse<ApartmentResponse> create(
        @AuthenticationPrincipal Jwt jwt,
        @Valid @RequestBody ApartmentRequests.Upsert request
    ) {
        support.requireBuildingAccess(request.buildingId(), jwt);
        return ApiResponse.of(201, apartmentService.createApartment(mapper.toApartment(request)));
    }

    @GetMapping
    public ApiResponse<PageResponse<ApartmentResponse>> list(
        @AuthenticationPrincipal Jwt jwt,
        @RequestParam(required = false) UUID buildingId,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size
    ) {
        var pageable = support.pageable(page, size);
        var actor = support.currentUser(jwt);
        if (RoleName.ADMIN.getValue().equals(actor.getRole().getName())) {
            return ApiResponse.of(200, PageResponse.from(apartmentService.findApartments(buildingId, pageable)));
        }
        if (RoleName.MANAGER.getValue().equals(actor.getRole().getName())) {
            if (buildingId != null) support.requireBuildingAccess(buildingId, jwt);
            var result = apartmentService.findApartmentsForManager(actor.getId(), buildingId, pageable);
            return ApiResponse.of(200, PageResponse.from(result));
        }

        var resident = residentService.findResidentByUserId(actor.getId())
            .orElseThrow(() -> new ApiException(HttpStatus.FORBIDDEN, "Resident profile was not found"));
        var owned = resident.apartments().stream().filter(link -> link.endDate() == null)
            .filter(link -> buildingId == null || buildingId.equals(link.buildingId()))
            .map(link -> apartmentService.findApartment(link.apartmentId()).orElse(null))
            .filter(java.util.Objects::nonNull).sorted(Comparator.comparing(ApartmentResponse::apartmentNumber)).toList();
        int start = (int) Math.min((long) page * size, owned.size());
        int end = Math.min(start + size, owned.size());
        var items = owned.subList(start, end);
        int pages = owned.isEmpty() ? 0 : (int) Math.ceil((double) owned.size() / size);
        return ApiResponse.of(200, new PageResponse<>(items, page, size, owned.size(), pages));
    }

    @GetMapping("/{id}")
    public ApiResponse<ApartmentResponse> get(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        support.requireApartmentAccess(id, jwt);
        return ApiResponse.of(200, apartmentService.findApartment(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Apartment was not found")));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ApiResponse<ApartmentResponse> update(
        @AuthenticationPrincipal Jwt jwt,
        @PathVariable UUID id,
        @Valid @RequestBody ApartmentRequests.Upsert request
    ) {
        support.requireApartmentAccess(id, jwt);
        support.requireBuildingAccess(request.buildingId(), jwt);
        return ApiResponse.of(200, apartmentService.updateApartment(id, mapper.toApartment(request)));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ApiResponse<OperationResponse> delete(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        support.requireApartmentAccess(id, jwt);
        return ApiResponse.of(200, apartmentService.deleteApartment(id));
    }
}
