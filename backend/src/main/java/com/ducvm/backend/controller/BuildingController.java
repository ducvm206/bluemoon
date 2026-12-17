package com.ducvm.backend.controller;

import com.ducvm.backend.enums.RoleName;


import com.ducvm.backend.dto.request.BuildingRequests;
import com.ducvm.backend.dto.response.ApiResponse;
import com.ducvm.backend.dto.response.BuildingResponse;
import com.ducvm.backend.dto.response.OperationResponse;
import com.ducvm.backend.dto.response.PageResponse;
import com.ducvm.backend.entity.User;
import com.ducvm.backend.exception.ApiException;
import com.ducvm.backend.service.BuildingService;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/buildings")
@PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
@RequiredArgsConstructor
public class BuildingController {
    private final BuildingService buildingService;
    private final ControllerSupport support;
    private final RequestEntityMapper mapper;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<BuildingResponse> create(
        @AuthenticationPrincipal Jwt jwt,
        @Valid @RequestBody BuildingRequests.Upsert request
    ) {
        User actor = support.currentUser(jwt);
        var entity = mapper.toBuilding(RoleName.MANAGER.getValue().equals(actor.getRole().getName())
            ? new BuildingRequests.Upsert(request.name(), request.address(), request.description(), actor.getId())
            : request);
        return ApiResponse.of(201, buildingService.createBuilding(entity));
    }

    @GetMapping
    public ApiResponse<PageResponse<BuildingResponse>> list(
        @AuthenticationPrincipal Jwt jwt,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size
    ) {
        User actor = support.currentUser(jwt);
        var pageable = support.pageable(page, size);
        var result = RoleName.MANAGER.getValue().equals(actor.getRole().getName())
            ? buildingService.findBuildingsForManager(actor.getId(), pageable)
            : buildingService.findBuildings(pageable);
        return ApiResponse.of(200, PageResponse.from(result));
    }

    @GetMapping("/{id}")
    public ApiResponse<BuildingResponse> get(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        support.requireBuildingAccess(id, jwt);
        return ApiResponse.of(200, buildingService.findBuilding(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Building was not found")));
    }

    @PutMapping("/{id}")
    public ApiResponse<BuildingResponse> update(
        @AuthenticationPrincipal Jwt jwt,
        @PathVariable UUID id,
        @Valid @RequestBody BuildingRequests.Upsert request
    ) {
        support.requireBuildingAccess(id, jwt);
        User actor = support.currentUser(jwt);
        var entity = mapper.toBuilding(RoleName.MANAGER.getValue().equals(actor.getRole().getName())
            ? new BuildingRequests.Upsert(request.name(), request.address(), request.description(), actor.getId())
            : request);
        return ApiResponse.of(200, buildingService.updateBuilding(id, entity));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<OperationResponse> delete(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        support.requireBuildingAccess(id, jwt);
        return ApiResponse.of(200, buildingService.deleteBuilding(id));
    }
}
