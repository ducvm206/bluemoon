package com.ducvm.backend.controller;

import com.ducvm.backend.dto.request.AuditLogRequests;
import com.ducvm.backend.dto.response.ApiResponse;
import com.ducvm.backend.dto.response.AuditLogResponse;
import com.ducvm.backend.dto.response.PageResponse;
import com.ducvm.backend.enums.RoleName;
import com.ducvm.backend.service.AuditLogService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/audit-logs")
@PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
@RequiredArgsConstructor
public class AuditLogController {
    private final AuditLogService auditLogService;
    private final ControllerSupport support;

    @GetMapping
    public ApiResponse<PageResponse<AuditLogResponse>> list(
        @AuthenticationPrincipal Jwt jwt,
        @Valid @ModelAttribute AuditLogRequests.Search search
    ) {
        var actor = support.currentUser(jwt);
        var userId = RoleName.MANAGER.getValue().equals(actor.getRole().getName()) ? actor.getId() : search.userId();
        var page = support.pageable(search.page(), search.size());
        return ApiResponse.of(200, PageResponse.from(auditLogService.findLogs(
            search.entityType(), search.entityId(), userId, page)));
    }
}
