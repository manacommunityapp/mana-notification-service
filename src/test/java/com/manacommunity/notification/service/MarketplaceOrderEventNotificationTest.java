package com.manacommunity.notification.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.manacommunity.common.event.DomainEventMessage;
import com.manacommunity.notification.domain.entity.DomainEventLog;
import com.manacommunity.notification.domain.entity.UserNotificationPreference;
import com.manacommunity.notification.domain.repository.DomainEventLogRepository;
import com.manacommunity.notification.domain.repository.NotificationDeliveryLogRepository;
import com.manacommunity.notification.domain.repository.UserNotificationPreferenceRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MarketplaceOrderEventNotificationTest {

    @Mock DomainEventLogRepository eventLogRepository;
    @Mock UserNotificationPreferenceRepository preferenceRepository;
    @Mock NotificationDeliveryLogRepository deliveryLogRepository;
    @Mock NotificationService notificationService;
    @Mock EmailDispatcherService emailDispatcher;
    @Mock FcmPushDispatcherService pushDispatcher;
    @Mock SmsDispatcherService smsDispatcher;
    @Mock WhatsAppDispatcherService whatsAppDispatcher;
    @Mock DeliveryRetryHandler retryHandler;

    @Test
    void processesMarketplaceOrderStatusChangedAndHonorsOptOutAndIdempotency() {
        NotificationOrchestratorService orchestrator = new NotificationOrchestratorService(
                eventLogRepository,
                preferenceRepository,
                deliveryLogRepository,
                notificationService,
                emailDispatcher,
                pushDispatcher,
                smsDispatcher,
                whatsAppDispatcher,
                retryHandler,
                new ObjectMapper()
        );

        DomainEventMessage msg = DomainEventMessage.create(
                "MARKETPLACE_ORDER_STATUS_CHANGED",
                10L,
                200L,
                "MARKET_ORDER",
                "101",
                "Order ORD-101 updated",
                "Status is now SHIPPED",
                "mana-community-marketplace"
        );
        msg.setMetadata(Map.of(
                "orderId", 101,
                "orderNumber", "ORD-101",
                "previousStatus", "CONFIRMED",
                "newStatus", "SHIPPED",
                "email", "buyer@mana.test"
        ));

        when(eventLogRepository.findByEventIdAndEventType(msg.getEventId(), "MARKETPLACE_ORDER_STATUS_CHANGED"))
                .thenReturn(Optional.empty())
                .thenReturn(Optional.of(DomainEventLog.builder().eventId(msg.getEventId()).eventType("MARKETPLACE_ORDER_STATUS_CHANGED").build()));
        when(eventLogRepository.save(any(DomainEventLog.class))).thenAnswer(inv -> inv.getArgument(0));
        when(preferenceRepository.findByCommunityIdAndUserId(10L, 200L))
                .thenReturn(Optional.of(UserNotificationPreference.builder()
                        .communityId(10L)
                        .userId(200L)
                        .inAppEnabled(true)
                        .pushEnabled(true)
                        .emailEnabled(true)
                        .marketplaceAlerts(false)
                        .build()));

        Map<String, Object> result = orchestrator.processDomainEvent(msg);
        assertThat(result.get("status")).isEqualTo("INGESTED");
        @SuppressWarnings("unchecked")
        Set<String> channels = (Set<String>) result.get("dispatchedChannels");
        assertThat(channels).contains("IN_APP", "WEBSOCKET");
        assertThat(channels).doesNotContain("PUSH_FCM", "EMAIL", "SMS");
        verifyNoInteractions(pushDispatcher, emailDispatcher, smsDispatcher);

        Map<String, Object> dupResult = orchestrator.processDomainEvent(msg);
        assertThat(dupResult.get("status")).isEqualTo("DUPLICATE_IGNORED");
    }
}
