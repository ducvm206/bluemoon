package com.ducvm.backend.controller;

import com.ducvm.backend.dto.request.UtilityReadingRequests;
import com.ducvm.backend.dto.response.ApiResponse;
import com.ducvm.backend.dto.response.UtilityReadingResponse;
import com.ducvm.backend.exception.ApiException;
import com.ducvm.backend.service.UtilityReadingService;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/utility-readings")
@PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
@RequiredArgsConstructor
public class UtilityReadingController {
    private final UtilityReadingService utilityReadingService;
    private final ControllerSupport support;
    private final RequestEntityMapper mapper;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<UtilityReadingResponse> create(
        @AuthenticationPrincipal Jwt jwt,
        @Valid @RequestBody UtilityReadingRequests.Upsert request
    ) {
        support.requireApartmentAccess(request.apartmentId(), jwt);
        return ApiResponse.of(201, utilityReadingService.recordReading(
            mapper.toUtilityReading(request, support.currentUserId(jwt))));
    }

    @GetMapping
    public ApiResponse<List<UtilityReadingResponse>> list(
        @AuthenticationPrincipal Jwt jwt,
        @RequestParam UUID apartmentId,
        @RequestParam LocalDate billingPeriod
    ) {
        support.requireApartmentAccess(apartmentId, jwt);
        return ApiResponse.of(200, utilityReadingService.findReadings(apartmentId, billingPeriod));
    }

    @GetMapping("/{id}")
    public ApiResponse<UtilityReadingResponse> get(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        var reading = utilityReadingService.findReading(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Utility reading was not found"));
        support.requireApartmentAccess(reading.apartmentId(), jwt);
        return ApiResponse.of(200, reading);
    }

    @PutMapping("/{id}")
    public ApiResponse<UtilityReadingResponse> update(
        @AuthenticationPrincipal Jwt jwt,
        @PathVariable UUID id,
        @Valid @RequestBody UtilityReadingRequests.Upsert request
    ) {
        var current = utilityReadingService.findReading(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Utility reading was not found"));
        support.requireApartmentAccess(current.apartmentId(), jwt);
        support.requireApartmentAccess(request.apartmentId(), jwt);
        return ApiResponse.of(200, utilityReadingService.updateReading(id,
            mapper.toUtilityReading(request, support.currentUserId(jwt))));
    }
}
