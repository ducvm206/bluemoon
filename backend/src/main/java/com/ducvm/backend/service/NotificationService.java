package com.ducvm.backend.service;

import com.ducvm.backend.entity.Notification;
import java.util.Collection;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface NotificationService {
    Notification sendNotification(Notification notification);

    int sendNotificationToUsers(Notification notification, Collection<UUID> userIds);

    Page<Notification> findNotifications(UUID userId, Pageable pageable);

    Notification markAsRead(UUID notificationId, UUID userId);
}
