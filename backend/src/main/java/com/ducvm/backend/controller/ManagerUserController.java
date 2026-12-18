package com.ducvm.backend.controller;

import com.ducvm.backend.dto.response.ApiResponse;
import com.ducvm.backend.dto.response.OperationResponse;
import com.ducvm.backend.entity.AuditLog;
import com.ducvm.backend.repository.UserRepository;
import com.ducvm.backend.service.AuditLogService;
import com.ducvm.backend.service.UserManagementService;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users")
@PreAuthorize("hasRole('MANAGER')")
@RequiredArgsConstructor
public class ManagerUserController {
    private final UserManagementService userManagementService;
    private final UserRepository userRepository;
    private final AuditLogService auditLogService;
    private final ControllerSupport support;

    @DeleteMapping("/{id}")
    public ApiResponse<OperationResponse> deleteResidentAccount(
        @AuthenticationPrincipal Jwt jwt,
        @PathVariable UUID id
    ) {
        support.requireCanDeleteUser(id, jwt);
        var target = userRepository.findById(id).orElseThrow();
        var actor = support.currentUser(jwt);
        AuditLog log = new AuditLog();
        log.setUser(actor);
        log.setAction("DELETE_USER");
        log.setEntityType("USER");
        log.setEntityId(id.toString());
        log.setOldValues(Map.of("email", target.getEmail(), "role", target.getRole().getName(),
            "fullName", target.getFullName()));
        var result = userManagementService.deleteUser(id);
        auditLogService.record(log);
        return ApiResponse.of(200, result);
    }
}
