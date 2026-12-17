package com.ducvm.backend.controller;

import com.ducvm.backend.dto.request.UserRequests;
import com.ducvm.backend.dto.response.ApiResponse;
import com.ducvm.backend.dto.response.OperationResponse;
import com.ducvm.backend.dto.response.PageResponse;
import com.ducvm.backend.dto.response.UserResponse;
import com.ducvm.backend.entity.User;
import com.ducvm.backend.entity.AuditLog;
import com.ducvm.backend.exception.ApiException;
import com.ducvm.backend.service.UserManagementService;
import com.ducvm.backend.service.AuditLogService;
import jakarta.validation.Valid;
import java.util.UUID;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/admin/users")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminUserController {
    private final UserManagementService userManagementService;
    private final ControllerSupport controllerSupport;
    private final AuditLogService auditLogService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<UserResponse> create(
        @AuthenticationPrincipal Jwt jwt,
        @Valid @RequestBody UserRequests.Create request
    ) {
        User user = new User();
        user.setEmail(request.email());
        user.setPasswordHash(request.password());
        user.setFullName(request.fullName());
        user.setPhone(request.phone());
        UserResponse created = userManagementService.createUser(user, request.role());
        recordAudit(jwt, "CREATE_USER", created.id(), null,
            Map.of("email", created.email(), "role", created.role().getValue()));
        return ApiResponse.of(201, created);
    }

    @GetMapping
    public ApiResponse<PageResponse<UserResponse>> list(
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size
    ) {
        return ApiResponse.of(200, PageResponse.from(userManagementService.findUsers(controllerSupport.pageable(page, size))));
    }

    @GetMapping("/{id}")
    public ApiResponse<UserResponse> get(@PathVariable UUID id) {
        return ApiResponse.of(200, userManagementService.findUser(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User was not found")));
    }

    @PutMapping("/{id}")
    public ApiResponse<UserResponse> update(
        @AuthenticationPrincipal Jwt jwt,
        @PathVariable UUID id,
        @Valid @RequestBody UserRequests.Update request
    ) {
        User changes = new User();
        changes.setFullName(request.fullName());
        changes.setPhone(request.phone());
        changes.setAvatarUrl(request.avatarUrl());
        UserResponse before = userManagementService.findUser(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User was not found"));
        UserResponse updated = userManagementService.updateUser(id, changes);
        recordAudit(jwt, "UPDATE_USER", id,
            Map.of("fullName", before.fullName(), "phone", before.phone() == null ? "" : before.phone()),
            Map.of("fullName", updated.fullName(), "phone", updated.phone() == null ? "" : updated.phone()));
        return ApiResponse.of(200, updated);
    }

    @PatchMapping("/{id}/status")
    public ApiResponse<UserResponse> setStatus(
        @AuthenticationPrincipal Jwt jwt,
        @PathVariable UUID id,
        @Valid @RequestBody UserRequests.UpdateStatus request
    ) {
        UserResponse before = userManagementService.findUser(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User was not found"));
        UserResponse updated = userManagementService.setUserStatus(id, request.status());
        recordAudit(jwt, "SET_USER_STATUS", id, Map.of("status", before.status().getValue()),
            Map.of("status", updated.status().getValue()));
        return ApiResponse.of(200, updated);
    }

    @DeleteMapping("/{id}")
    public ApiResponse<OperationResponse> delete(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        UserResponse before = userManagementService.findUser(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User was not found"));
        OperationResponse result = userManagementService.deleteUser(id);
        recordAudit(jwt, "DELETE_USER", id,
            Map.of("email", before.email(), "role", before.role().getValue(), "fullName", before.fullName()), null);
        return ApiResponse.of(200, result);
    }

    private void recordAudit(
        Jwt jwt,
        String action,
        UUID targetId,
        Map<String, Object> oldValues,
        Map<String, Object> newValues
    ) {
        AuditLog log = new AuditLog();
        log.setUser(controllerSupport.currentUser(jwt));
        log.setAction(action);
        log.setEntityType("USER");
        log.setEntityId(targetId.toString());
        log.setOldValues(oldValues);
        log.setNewValues(newValues);
        auditLogService.record(log);
    }
}
