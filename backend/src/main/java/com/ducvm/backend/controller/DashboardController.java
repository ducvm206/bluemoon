package com.ducvm.backend.controller;

import com.ducvm.backend.enums.RoleName;


import com.ducvm.backend.dto.response.ApiResponse;
import com.ducvm.backend.dto.response.DashboardResponses;
import com.ducvm.backend.service.DashboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/dashboard")
@RequiredArgsConstructor
public class DashboardController {
    private final DashboardService dashboardService;
    private final ControllerSupport support;

    @GetMapping("/manager")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ApiResponse<DashboardResponses.Manager> manager(@AuthenticationPrincipal Jwt jwt) {
        var actor = support.currentUser(jwt);
        var scopeId = RoleName.ADMIN.getValue().equals(actor.getRole().getName()) ? null : actor.getId();
        return ApiResponse.of(200, dashboardService.getManagerDashboard(scopeId));
    }

    @GetMapping("/resident")
    @PreAuthorize("hasRole('RESIDENT')")
    public ApiResponse<DashboardResponses.Resident> resident(@AuthenticationPrincipal Jwt jwt) {
        return ApiResponse.of(200, dashboardService.getResidentDashboard(support.currentUserId(jwt)));
    }
}
