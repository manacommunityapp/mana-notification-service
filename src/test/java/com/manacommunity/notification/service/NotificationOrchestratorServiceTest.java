package com.manacommunity.notification.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.manacommunity.notification.domain.entity.DomainEventLog;
import com.manacommunity.notification.domain.entity.Notification.NotificationPriority;
import com.manacommunity.notification.domain.entity.UserNotificationPreference;
import com.manacommunity.notification.domain.repository.DomainEventLogRepository;
import com.manacommunity.notification.domain.repository.NotificationDeliveryLogRepository;
import com.manacommunity.notification.domain.repository.UserNotificationPreferenceRepository;
import com.manacommunity.notification.dto.DomainEventIngestRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationOrchestratorServiceTest {

    @Mock
    private DomainEventLogRepository eventLogRepository;

    @Mock
    private UserNotificationPreferenceRepository preferenceRepository;

    @Mock
    private NotificationDeliveryLogRepository deliveryLogRepository;

    @Mock
    private NotificationService notificationService;

    @Mock
    private EmailDispatcherService emailDispatcher;

    @Mock
    private FcmPushDispatcherService pushDispatcher;

    @Mock
    private SmsDispatcherService smsDispatcher;

    @Mock
    private WhatsAppDispatcherService whatsAppDispatcher;

    @Mock
    private DeliveryRetryHandler retryHandler;

    private NotificationOrchestratorService orchestrator;

    @BeforeEach
    void setUp() {
        orchestrator = new NotificationOrchestratorService(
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
    }

    @Test
    void testDuplicateEventIgnoredByIdempotency() {
        DomainEventIngestRequest req = new DomainEventIngestRequest(
                "MARKETPLACE_ORDER_PLACED",
                "evt-101",
                1L,
                20L,
                "ORDER",
                "999",
                NotificationPriority.NORMAL,
                "Order Placed",
                "Your order has been placed",
                null,
                null
        );

        when(eventLogRepository.findByEventIdAndEventType("evt-101", "MARKETPLACE_ORDER_PLACED"))
                .thenReturn(Optional.of(new DomainEventLog()));

        Map<String, Object> result = orchestrator.processDomainEvent(req);

        assertEquals("DUPLICATE_IGNORED", result.get("status"));
        assertEquals("evt-101", result.get("eventId"));
        verify(notificationService, never()).dispatchNotification(any());
    }

    @Test
    void testNewDomainEventIngestionAndRouting() {
        DomainEventIngestRequest req = new DomainEventIngestRequest(
                "MARKETPLACE_ORDER_PLACED",
                "evt-102",
                1L,
                20L,
                "ORDER",
                "999",
                NotificationPriority.NORMAL,
                "Order Placed",
                "Your order has been placed",
                null,
                "/orders/999"
        );

        when(eventLogRepository.findByEventIdAndEventType("evt-102", "MARKETPLACE_ORDER_PLACED"))
                .thenReturn(Optional.empty());

        UserNotificationPreference pref = UserNotificationPreference.builder()
                .communityId(1L)
                .userId(20L)
                .inAppEnabled(true)
                .pushEnabled(true)
                .marketplaceAlerts(true)
                .build();
        when(preferenceRepository.findByCommunityIdAndUserId(1L, 20L)).thenReturn(Optional.of(pref));

        Map<String, Object> result = orchestrator.processDomainEvent(req);

        assertEquals("INGESTED", result.get("status"));
        assertEquals("evt-102", result.get("eventId"));
        @SuppressWarnings("unchecked")
        Set<String> channels = (Set<String>) result.get("dispatchedChannels");
        assertTrue(channels.contains("IN_APP"));
        assertTrue(channels.contains("WEBSOCKET"));
        assertTrue(channels.contains("PUSH_FCM"));
        verify(notificationService, times(1)).dispatchNotification(any());
        verify(pushDispatcher, times(1)).sendPush(eq(20L), any(), any(), any());
    }

    @Test
    void testUserOptOutSuppressesCategoryNotification() {
        DomainEventIngestRequest req = new DomainEventIngestRequest(
                "MARKETPLACE_ORDER_PLACED",
                "evt-103",
                1L,
                20L,
                "ORDER",
                "999",
                NotificationPriority.NORMAL,
                "Order Placed",
                "Your order has been placed",
                null,
                null
        );

        when(eventLogRepository.findByEventIdAndEventType("evt-103", "MARKETPLACE_ORDER_PLACED"))
                .thenReturn(Optional.empty());

        // Marketplace alerts explicitly disabled
        UserNotificationPreference pref = UserNotificationPreference.builder()
                .communityId(1L)
                .userId(20L)
                .inAppEnabled(true)
                .pushEnabled(true)
                .marketplaceAlerts(false)
                .build();
        when(preferenceRepository.findByCommunityIdAndUserId(1L, 20L)).thenReturn(Optional.of(pref));

        Map<String, Object> result = orchestrator.processDomainEvent(req);

        assertEquals("INGESTED", result.get("status"));
        @SuppressWarnings("unchecked")
        Set<String> channels = (Set<String>) result.get("dispatchedChannels");
        assertTrue(channels.contains("IN_APP"));
        assertFalse(channels.contains("PUSH_FCM"));
        verify(pushDispatcher, never()).sendPush(any(), any(), any(), any());
    }

    @Test
    void testUrgentEventBypassesOptOut() {
        DomainEventIngestRequest req = new DomainEventIngestRequest(
                "EMERGENCY_SOS_TRIGGERED",
                "evt-104",
                1L,
                20L,
                "EMERGENCY",
                "55",
                NotificationPriority.URGENT,
                "Emergency SOS",
                "Help needed in Block B",
                Map.of("phone", "+1234567890"),
                null
        );

        when(eventLogRepository.findByEventIdAndEventType("evt-104", "EMERGENCY_SOS_TRIGGERED"))
                .thenReturn(Optional.empty());

        // All general alerts turned off
        UserNotificationPreference pref = UserNotificationPreference.builder()
                .communityId(1L)
                .userId(20L)
                .pushEnabled(false)
                .smsEnabled(false)
                .build();
        when(preferenceRepository.findByCommunityIdAndUserId(1L, 20L)).thenReturn(Optional.of(pref));

        Map<String, Object> result = orchestrator.processDomainEvent(req);

        assertEquals("INGESTED", result.get("status"));
        @SuppressWarnings("unchecked")
        Set<String> channels = (Set<String>) result.get("dispatchedChannels");
        // Urgent overrides push & in-app
        assertTrue(channels.contains("PUSH_FCM"));
        assertTrue(channels.contains("IN_APP"));
    }
}
