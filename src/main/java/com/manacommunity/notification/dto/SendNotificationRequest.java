package com.manacommunity.notification.dto;

import com.manacommunity.notification.domain.entity.Notification.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.List;
import java.util.Map;

public record SendNotificationRequest(
        @NotNull Long communityId,
        List<Long> recipientUserIds, // if null or empty, broadcast to community
        @NotNull NotificationType type,
        @NotNull NotificationCategory category,
        NotificationPriority priority,
        @NotBlank String title,
        String body,
        String icon,
        String actionUrl,
        String referenceType,
        Long referenceId,
        Map<String, Object> templateVariables,
        boolean sendEmail,
        boolean sendPush,
        boolean sendWebSocket
) {}
