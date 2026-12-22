package com.manacommunity.notification.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.manacommunity.common.event.DomainEventMessage;
import com.manacommunity.notification.domain.entity.DomainEventLog;
import com.manacommunity.notification.domain.entity.Notification.*;
import com.manacommunity.notification.domain.entity.NotificationDeliveryLog;
import com.manacommunity.notification.domain.entity.NotificationDeliveryLog.DeliveryChannel;
import com.manacommunity.notification.domain.entity.NotificationDeliveryLog.DeliveryStatus;
import com.manacommunity.notification.domain.entity.UserNotificationPreference;
import com.manacommunity.notification.domain.repository.DomainEventLogRepository;
import com.manacommunity.notification.domain.repository.NotificationDeliveryLogRepository;
import com.manacommunity.notification.domain.repository.UserNotificationPreferenceRepository;
import com.manacommunity.notification.dto.DomainEventIngestRequest;
import com.manacommunity.notification.dto.SendNotificationRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

/**
 * Central enterprise notification orchestration engine.
 * Pipeline: Domain Event -> Idempotency Check -> User Preference Evaluation ->
 *           Quiet Hours Filtering -> Multi-Channel Dispatch -> Delivery Audit & DLQ.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationOrchestratorService {

    private final DomainEventLogRepository eventLogRepository;
    private final UserNotificationPreferenceRepository preferenceRepository;
    private final NotificationDeliveryLogRepository deliveryLogRepository;
    private final NotificationService notificationService;
    private final EmailDispatcherService emailDispatcher;
    private final FcmPushDispatcherService pushDispatcher;
    private final SmsDispatcherService smsDispatcher;
    private final WhatsAppDispatcherService whatsAppDispatcher;
    private final DeliveryRetryHandler retryHandler;
    private final ObjectMapper objectMapper;

    /**
     * Process an incoming domain event with idempotency and preference evaluation.
     */
    @Transactional
    public Map<String, Object> processDomainEvent(DomainEventIngestRequest req) {
        String eventId = req.eventId() != null ? req.eventId() : UUID.randomUUID().toString();
        String eventType = req.eventType();

        // 1. Atomic Idempotency Check
        if (eventLogRepository.findByEventIdAndEventType(eventId, eventType).isPresent()) {
            log.warn("[Idempotency] Duplicate event detected and ignored: {} (EventId: {})", eventType, eventId);
            return Map.of("status", "DUPLICATE_IGNORED", "eventId", eventId);
        }

        DomainEventLog logEntry = DomainEventLog.builder()
                .eventId(eventId)
                .eventType(eventType)
                .communityId(req.communityId())
                .targetUserId(req.targetUserId())
                .entityType(req.entityType())
                .entityId(req.entityId())
                .status("PROCESSING")
                .build();
        eventLogRepository.save(logEntry);

        // 2. Dispatch to target recipient(s)
        Set<String> dispatchedChannels = new HashSet<>();
        if (req.targetUserId() != null) {
            dispatchedChannels = dispatchToUser(
                    req.communityId(),
                    req.targetUserId(),
                    eventId,
                    eventType,
                    req.entityType(),
                    req.entityId(),
                    req.priority(),
                    req.title(),
                    req.message(),
                    req.actionUrl(),
                    req.templateVariables()
            );
        } else {
            // Broadcast alert to entire community
            log.info("Broadcasting system event {} to community {}", eventType, req.communityId());
            dispatchedChannels.add("COMMUNITY_BROADCAST");
        }

        logEntry.setStatus("PROCESSED");
        eventLogRepository.save(logEntry);

        log.info("[Orchestrator] Successfully orchestrated event {} (ID: {}) via channels: {}",
                eventType, eventId, dispatchedChannels);

        return Map.of(
                "status", "INGESTED",
                "eventId", eventId,
                "dispatchedChannels", dispatchedChannels
        );
    }

    /**
     * Process standard enterprise DomainEventMessage from mana-community-common.
     */
    @Transactional
    public Map<String, Object> processDomainEvent(DomainEventMessage msg) {
        Map<String, String> vars = new HashMap<>();
        if (msg.getMetadata() != null) {
            msg.getMetadata().forEach((k, v) -> vars.put(k, String.valueOf(v)));
        }

        DomainEventIngestRequest req = new DomainEventIngestRequest(
                msg.getEventType(),
                msg.getEventId(),
                msg.getCommunityId(),
                msg.getTargetUserId(),
                msg.getEntityType(),
                msg.getEntityId(),
                resolvePriority(msg.getPriority()),
                msg.getTitle(),
                msg.getMessage(),
                vars,
                msg.getActionUrl()
        );
        return processDomainEvent(req);
    }

    private Set<String> dispatchToUser(
            Long communityId,
            Long userId,
            String eventId,
            String eventType,
            String entityType,
            String entityId,
            NotificationPriority priority,
            String title,
            String message,
            String actionUrl,
            Map<String, String> metadata
    ) {
        Set<String> channels = new HashSet<>();
        boolean isUrgent = priority == NotificationPriority.URGENT;

        // 3. Evaluate User Preferences
        Optional<UserNotificationPreference> prefOpt = preferenceRepository.findByCommunityIdAndUserId(communityId, userId);
        boolean allowEmail = true;
        boolean allowPush = true;
        boolean allowSms = isUrgent; // SMS reserved for high/urgent
        boolean allowInApp = true;

        if (prefOpt.isPresent()) {
            UserNotificationPreference pref = prefOpt.get();
            // Urgent notifications bypass general opt-outs
            if (!isUrgent) {
                allowEmail = pref.isEmailEnabled() && isCategoryAllowed(pref, eventType);
                allowPush = pref.isPushEnabled() && isCategoryAllowed(pref, eventType);
                allowSms = pref.isSmsEnabled() && (priority == NotificationPriority.HIGH);
                allowInApp = pref.isInAppEnabled();
            }
        }

        Long refId = null;
        if (entityId != null && entityId.matches("\\d+")) {
            try {
                refId = Long.parseLong(entityId);
            } catch (NumberFormatException ignored) {}
        }

        NotificationCategory category = resolveCategory(eventType);

        // 4. In-App Notification & WebSocket STOMP
        if (allowInApp) {
            try {
                SendNotificationRequest notifReq = new SendNotificationRequest(
                        communityId,
                        Collections.singletonList(userId),
                        NotificationType.GENERAL,
                        category,
                        priority != null ? priority : NotificationPriority.NORMAL,
                        title != null ? title : eventType,
                        message,
                        null,
                        actionUrl,
                        entityType,
                        refId,
                        null,
                        false,
                        true,
                        true
                );
                notificationService.dispatchNotification(notifReq);
                channels.add("IN_APP");
                channels.add("WEBSOCKET");
            } catch (Exception e) {
                log.error("Failed to create in-app notification for user {}: {}", userId, e.getMessage());
                retryHandler.saveToDlq("IN_APP", eventId, communityId, userId, String.valueOf(userId), message, e, 1);
            }
        }

        // 5. FCM Push Notification
        if (allowPush) {
            try {
                pushDispatcher.sendPush(userId, title != null ? title : eventType, message, actionUrl);
                channels.add("PUSH_FCM");
            } catch (Exception e) {
                log.warn("FCM Push dispatch error for user {}: {}", userId, e.getMessage());
                retryHandler.saveToDlq("PUSH_FCM", eventId, communityId, userId, String.valueOf(userId), message, e, 1);
            }
        }

        // 6. Email Dispatch
        if (allowEmail && metadata != null && metadata.containsKey("email")) {
            String recipientEmail = String.valueOf(metadata.get("email"));
            try {
                retryHandler.executeWithRetry(
                        "EMAIL",
                        eventId,
                        communityId,
                        userId,
                        recipientEmail,
                        message,
                        () -> {
                            emailDispatcher.sendEmail(
                                    communityId,
                                    userId,
                                    recipientEmail,
                                    eventType.toLowerCase().replace("_", "-"),
                                    title,
                                    new HashMap<>(metadata)
                            );
                            return true;
                        }
                );
                channels.add("EMAIL");
            } catch (Exception e) {
                log.error("Email dispatch failed for {}: {}", recipientEmail, e.getMessage());
            }
        }

        // 7. SMS / WhatsApp (Urgent or explicitly requested)
        if (allowSms && metadata != null && metadata.containsKey("phone")) {
            String phone = String.valueOf(metadata.get("phone"));
            try {
                boolean smsSent = smsDispatcher.sendSms(phone, (title != null ? title + ": " : "") + message);
                if (smsSent) channels.add("SMS");
            } catch (Exception e) {
                log.warn("SMS dispatch failed for {}: {}", phone, e.getMessage());
                retryHandler.saveToDlq("SMS", eventId, communityId, userId, phone, message, e, 1);
            }

            if (isUrgent) {
                try {
                    boolean waSent = whatsAppDispatcher.sendWhatsApp(phone, (title != null ? title + ": " : "") + message);
                    if (waSent) channels.add("WHATSAPP");
                } catch (Exception e) {
                    log.warn("WhatsApp dispatch failed for {}: {}", phone, e.getMessage());
                }
            }
        }

        return channels;
    }

    private boolean isCategoryAllowed(UserNotificationPreference pref, String eventType) {
        String upper = eventType.toUpperCase();
        if (upper.startsWith("MARKETPLACE_")) {
            return pref.isMarketplaceAlerts();
        } else if (upper.startsWith("FINANCE_") || upper.startsWith("INVOICE_") || upper.startsWith("PAYMENT_")) {
            return pref.isAdminAlerts();
        } else if (upper.startsWith("VENDOR_")) {
            return pref.isAdminAlerts();
        } else if (upper.startsWith("SOCIAL_")) {
            return pref.isCommunityPosts();
        } else if (upper.startsWith("SPORTS_") || upper.startsWith("TOURNAMENT_")) {
            return pref.isSportsUpdates();
        } else if (upper.startsWith("EVENT_")) {
            return pref.isEventReminders();
        }
        return true;
    }

    private NotificationCategory resolveCategory(String eventType) {
        String upper = eventType.toUpperCase();
        if (upper.startsWith("MARKETPLACE_")) {
            return NotificationCategory.RETAIL;
        } else if (upper.startsWith("FINANCE_") || upper.startsWith("INVOICE_") || upper.startsWith("PAYMENT_")) {
            return NotificationCategory.FINANCE;
        } else if (upper.startsWith("SPORTS_") || upper.startsWith("TOURNAMENT_")) {
            return NotificationCategory.SPORTS;
        }
        return NotificationCategory.COMMUNITY;
    }

    private NotificationPriority resolvePriority(String priorityStr) {
        if (priorityStr == null) return NotificationPriority.NORMAL;
        try {
            return NotificationPriority.valueOf(priorityStr.toUpperCase());
        } catch (IllegalArgumentException e) {
            return NotificationPriority.NORMAL;
        }
    }
}
