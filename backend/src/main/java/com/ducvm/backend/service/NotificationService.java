package com.ducvm.backend.service;

import com.ducvm.backend.entity.Notification;
import com.ducvm.backend.dto.response.NotificationResponse;
import java.util.Collection;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface NotificationService {
    NotificationResponse sendNotification(Notification notification);

    java.util.List<NotificationResponse> sendNotificationToUsers(Notification notification, Collection<UUID> userIds);

    Page<NotificationResponse> findNotifications(UUID userId, Pageable pageable);

    NotificationResponse markAsRead(UUID notificationId, UUID userId);
}
