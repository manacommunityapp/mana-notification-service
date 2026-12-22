package com.manacommunity.notification.dto;

import com.manacommunity.notification.domain.entity.Notification.*;
import java.time.Instant;

public record NotificationItemResponse(
        Long id,
        Long communityId,
        Long userId,
        NotificationType type,
        NotificationCategory category,
        NotificationPriority priority,
        String title,
        String body,
        String icon,
        String actionUrl,
        String referenceType,
        Long referenceId,
        boolean read,
        Instant readAt,
        String metadataJson,
        Instant createdAt
) {}
