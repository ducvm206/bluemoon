package com.ducvm.backend.controller;

import com.ducvm.backend.dto.request.NotificationRequests;
import com.ducvm.backend.dto.response.ApiResponse;
import com.ducvm.backend.dto.response.NotificationResponse;
import com.ducvm.backend.dto.response.PageResponse;
import com.ducvm.backend.entity.Notification;
import com.ducvm.backend.enums.RoleName;
import com.ducvm.backend.service.NotificationService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/notifications")
@PreAuthorize("isAuthenticated()")
@RequiredArgsConstructor
public class NotificationController {
    private final NotificationService notificationService;
    private final ControllerSupport support;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ApiResponse<List<NotificationResponse>> send(
        @AuthenticationPrincipal Jwt jwt,
        @Valid @RequestBody NotificationRequests.Send request
    ) {
        var actor = support.currentUser(jwt);
        if (RoleName.MANAGER.getValue().equals(actor.getRole().getName())) {
            request.recipientUserIds().forEach(recipientId -> support.requireResidentUserAccess(recipientId, jwt));
        }
        Notification notification = new Notification();
        notification.setCreatedBy(actor);
        notification.setTitle(request.title());
        notification.setMessage(request.message());
        notification.setType(request.type().getValue());
        var created = notificationService.sendNotificationToUsers(notification, request.recipientUserIds());
        return ApiResponse.of(201, created);
    }

    @GetMapping
    public ApiResponse<PageResponse<NotificationResponse>> list(
        @AuthenticationPrincipal Jwt jwt,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size
    ) {
        UUID userId = support.currentUserId(jwt);
        return ApiResponse.of(200, PageResponse.from(notificationService.findNotifications(
            userId, support.pageable(page, size))));
    }

    @PostMapping("/{id}/read")
    public ApiResponse<NotificationResponse> markRead(
        @AuthenticationPrincipal Jwt jwt,
        @PathVariable UUID id
    ) {
        return ApiResponse.of(200, notificationService.markAsRead(id, support.currentUserId(jwt)));
    }
}
