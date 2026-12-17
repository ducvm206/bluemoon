package com.ducvm.backend.controller;

import com.ducvm.backend.dto.request.ReportRequests;
import com.ducvm.backend.dto.response.ApiResponse;
import com.ducvm.backend.dto.response.ReportResponses;
import com.ducvm.backend.enums.RoleName;
import com.ducvm.backend.exception.ApiException;
import com.ducvm.backend.service.ReportService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/reports")
@PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
@RequiredArgsConstructor
public class ReportController {
    private final ReportService reportService;
    private final ControllerSupport support;

    @GetMapping("/revenue")
    public ApiResponse<ReportResponses.CsvExport> revenue(
        @AuthenticationPrincipal Jwt jwt,
        @Valid @ModelAttribute ReportRequests.DateRange request
    ) {
        checkBuilding(request.buildingId(), jwt);
        return ApiResponse.of(200, reportService.exportRevenueCsv(request.from(), request.to(), request.buildingId()));
    }

    @GetMapping("/collection")
    public ApiResponse<ReportResponses.CsvExport> collection(
        @AuthenticationPrincipal Jwt jwt,
        @Valid @ModelAttribute ReportRequests.DateRange request
    ) {
        checkBuilding(request.buildingId(), jwt);
        return ApiResponse.of(200, reportService.exportCollectionCsv(request.from(), request.to(), request.buildingId()));
    }

    @GetMapping("/debts")
    public ApiResponse<ReportResponses.CsvExport> debts(
        @AuthenticationPrincipal Jwt jwt,
        @Valid @ModelAttribute ReportRequests.DebtAsOf request
    ) {
        checkBuilding(request.buildingId(), jwt);
        return ApiResponse.of(200, reportService.exportDebtCsv(request.asOfDate(), request.buildingId()));
    }

    private void checkBuilding(java.util.UUID buildingId, Jwt jwt) {
        if (RoleName.MANAGER.getValue().equals(support.currentUser(jwt).getRole().getName())) {
            if (buildingId == null) throw new ApiException(HttpStatus.BAD_REQUEST, "Manager must choose a building");
            support.requireBuildingAccess(buildingId, jwt);
        }
    }
}
