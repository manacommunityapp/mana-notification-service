package com.manacommunity.notification.service;

import com.manacommunity.notification.domain.entity.Notification;
import com.manacommunity.notification.domain.entity.Notification.*;
import com.manacommunity.notification.domain.repository.NotificationRepository;
import com.manacommunity.notification.dto.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class NotificationService {

    private final NotificationRepository repo;
    private final EmailDispatcherService emailDispatcher;
    private final WebSocketDispatcherService wsDispatcher;
    private final FcmPushDispatcherService pushDispatcher;

    @Transactional
    public void dispatchNotification(SendNotificationRequest req) {
        List<Long> recipients = req.recipientUserIds();

        if (recipients != null && !recipients.isEmpty()) {
            for (Long userId : recipients) {
                createAndDeliver(req, userId);
            }
        } else {
            // Community broadcast (sample placeholder for system/admin alerts)
            log.info("Broadcasting notification '{}' to community {}", req.title(), req.communityId());
        }
    }

    private void createAndDeliver(SendNotificationRequest req, Long userId) {
        Notification notification = Notification.builder()
                .communityId(req.communityId())
                .userId(userId)
                .type(req.type())
                .category(req.category())
                .priority(req.priority() != null ? req.priority() : NotificationPriority.NORMAL)
                .title(req.title())
                .body(req.body())
                .icon(req.icon())
                .actionUrl(req.actionUrl())
                .referenceType(req.referenceType())
                .referenceId(req.referenceId())
                .build();

        Notification saved = repo.save(notification);
        NotificationItemResponse res = toResponse(saved);

        if (req.sendWebSocket()) {
            wsDispatcher.pushToUser(userId, res);
        }
        if (req.sendPush()) {
            pushDispatcher.sendPush(userId, req.title(), req.body(), req.actionUrl());
        }
        if (req.sendEmail()) {
            String templateCode = req.type().name();
            emailDispatcher.sendEmail(
                    req.communityId(), userId, "user-" + userId + "@mana.community",
                    templateCode, req.title(), req.templateVariables()
            );
        }
    }

    public Page<NotificationItemResponse> getNotifications(Long userId, NotificationCategory category, Pageable pageable) {
        if (category != null) {
            return repo.findByUserIdAndCategoryAndDismissedFalseOrderByCreatedAtDesc(userId, category, pageable)
                    .map(this::toResponse);
        }
        return repo.findByUserIdAndDismissedFalseOrderByCreatedAtDesc(userId, pageable)
                .map(this::toResponse);
    }

    public long getUnreadCount(Long userId) {
        return repo.countByUserIdAndReadFalseAndDismissedFalse(userId);
    }

    @Transactional
    public int markAsRead(Long userId, List<Long> ids) {
        return repo.markAsRead(userId, ids, Instant.now());
    }

    @Transactional
    public int markAllAsRead(Long userId) {
        return repo.markAllAsRead(userId, Instant.now());
    }

    @Transactional
    public int dismiss(Long userId, Long notificationId) {
        return repo.dismiss(userId, notificationId);
    }

    @Transactional
    public int dismissAll(Long userId) {
        return repo.dismissAll(userId);
    }

    public NotificationItemResponse toResponse(Notification n) {
        return new NotificationItemResponse(
                n.getId(), n.getCommunityId(), n.getUserId(),
                n.getType(), n.getCategory(), n.getPriority(),
                n.getTitle(), n.getBody(), n.getIcon(),
                n.getActionUrl(), n.getReferenceType(), n.getReferenceId(),
                n.isRead(), n.getReadAt(), n.getMetadataJson(), n.getCreatedAt()
        );
    }
}
