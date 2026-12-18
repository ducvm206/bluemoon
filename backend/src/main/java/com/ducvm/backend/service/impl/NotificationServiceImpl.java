package com.ducvm.backend.service.impl;

import com.ducvm.backend.dto.response.NotificationResponse;
import com.ducvm.backend.entity.Notification;
import com.ducvm.backend.exception.ApiException;
import com.ducvm.backend.repository.NotificationRepository;
import com.ducvm.backend.repository.UserRepository;
import com.ducvm.backend.service.NotificationService;
import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class NotificationServiceImpl implements NotificationService {
    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;

    @Override
    public NotificationResponse sendNotification(Notification notification) {
        return ServiceResponseMapper.toResponse(notificationRepository.save(notification));
    }

    @Override
    public List<NotificationResponse> sendNotificationToUsers(Notification notification, Collection<UUID> userIds) {
        List<Notification> notifications = userIds.stream().distinct().map(userId -> {
            var recipient = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Notification recipient was not found"));
            Notification copy = new Notification();
            copy.setUser(recipient);
            copy.setCreatedBy(notification.getCreatedBy());
            copy.setTitle(notification.getTitle());
            copy.setMessage(notification.getMessage());
            copy.setType(notification.getType());
            copy.setRead(false);
            return copy;
        }).toList();
        return notificationRepository.saveAll(notifications).stream()
            .map(ServiceResponseMapper::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Page<NotificationResponse> findNotifications(UUID userId, Pageable pageable) {
        return notificationRepository.findByUser_IdOrderByCreatedAtDesc(userId, pageable)
            .map(ServiceResponseMapper::toResponse);
    }

    @Override
    public NotificationResponse markAsRead(UUID notificationId, UUID userId) {
        Notification notification = notificationRepository.findById(notificationId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Notification was not found"));
        if (!notification.getUser().getId().equals(userId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Notification belongs to another user");
        }
        if (!notification.isRead()) {
            notification.setRead(true);
            notification.setReadAt(OffsetDateTime.now());
        }
        return ServiceResponseMapper.toResponse(notificationRepository.save(notification));
    }
}
