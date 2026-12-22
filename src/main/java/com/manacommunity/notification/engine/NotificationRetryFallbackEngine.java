package com.manacommunity.notification.engine;

import com.manacommunity.notification.domain.entity.NotificationAuditLog;
import com.manacommunity.notification.domain.repository.NotificationAuditLogRepository;
import com.manacommunity.notification.dto.NotificationDtos.UnifiedNotificationRequest;
import com.manacommunity.notification.dto.NotificationDtos.UnifiedNotificationResult;
import com.manacommunity.notification.domain.enums.NotificationEnums.DeliveryStatus;
import com.manacommunity.notification.domain.enums.NotificationEnums.DeliveryStrategy;
import com.manacommunity.notification.domain.enums.NotificationEnums.NotificationChannel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationRetryFallbackEngine {

    private final NotificationAuditLogRepository auditLogRepository;

    private static final List<NotificationChannel> CASCADE_ORDER = List.of(
            NotificationChannel.PUSH,
            NotificationChannel.WHATSAPP,
            NotificationChannel.SMS,
            NotificationChannel.EMAIL
    );

    public Optional<NotificationChannel> determineNextFallbackChannel(NotificationChannel failedChannel) {
        int idx = CASCADE_ORDER.indexOf(failedChannel);
        if (idx >= 0 && idx < CASCADE_ORDER.size() - 1) {
            return Optional.of(CASCADE_ORDER.get(idx + 1));
        }
        return Optional.empty();
    }

    public UnifiedNotificationRequest buildFallbackRequest(NotificationAuditLog failedLog, NotificationChannel nextChannel) {
        return UnifiedNotificationRequest.builder()
                .recipientUserId(failedLog.getUser().getId())
                .category(failedLog.getCategory())
                .priority(failedLog.getPriority())
                .strategy(DeliveryStrategy.FALLBACK_CASCADE)
                .explicitChannels(List.of(nextChannel))
                .title(failedLog.getTitle())
                .body(failedLog.getBody())
                .build();
    }
}
