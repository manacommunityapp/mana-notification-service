package com.manacommunity.notification.dto;

import com.manacommunity.notification.domain.entity.Notification.NotificationPriority;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Builder;

import java.util.Map;

@Builder
public record DomainEventIngestRequest(
        @NotBlank String eventType,
        @NotBlank String eventId,
        @NotNull Long communityId,
        Long targetUserId,
        String entityType,
        String entityId,
        NotificationPriority priority,
        String title,
        String message,
        Map<String, String> templateVariables,
        String actionUrl
) {}
