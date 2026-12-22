package com.manacommunity.notification.controller;

import com.manacommunity.notification.domain.entity.NotificationDeliveryLog;
import com.manacommunity.notification.domain.entity.NotificationDeliveryLog.DeliveryStatus;
import com.manacommunity.notification.domain.repository.NotificationDeliveryLogRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Map;
import java.util.Optional;

@Tag(name = "Delivery Webhooks", description = "Callback Receiver for Provider Delivery Statuses")
@Slf4j
@RestController
@RequestMapping("/api/notifications/webhooks")
@RequiredArgsConstructor
public class DeliveryWebhookController {

    private final NotificationDeliveryLogRepository logRepo;

    @Value("${notification.webhook.secret:}")
    private String configuredWebhookSecret;

    public record WebhookStatusUpdate(
            String providerMessageId,
            String status, // DELIVERED, BOUNCED, FAILED
            String errorMessage
    ) {}

    @Operation(summary = "Ingest delivery status receipt from external messaging providers")
    @PostMapping("/status")
    public ResponseEntity<Map<String, Object>> updateStatus(
            @RequestHeader(value = "X-Webhook-Secret", required = false) String webhookSecret,
            @RequestHeader(value = "X-Webhook-Signature", required = false) String webhookSignature,
            @RequestBody WebhookStatusUpdate update) {
        if (!verifyWebhookCredentials(webhookSecret, webhookSignature)) {
            log.warn("[Webhook Receiver] Rejected unauthorized delivery webhook request");
            return ResponseEntity.status(403).body(Map.of("error", "Invalid webhook signature"));
        }
        log.info("[Webhook Receiver] Received delivery status update for message '{}': {}",
                update.providerMessageId(), update.status());

        if (update.providerMessageId() == null || update.providerMessageId().isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "providerMessageId is required"));
        }

        Optional<NotificationDeliveryLog> logOpt = logRepo.findByProviderMessageId(update.providerMessageId());
        if (logOpt.isEmpty()) {
            log.warn("[Webhook Receiver] Delivery log not found for providerMessageId: {}", update.providerMessageId());
            return ResponseEntity.ok(Map.of("status", "NOT_FOUND_ACKNOWLEDGED"));
        }

        NotificationDeliveryLog deliveryLog = logOpt.get();
        try {
            DeliveryStatus newStatus = DeliveryStatus.valueOf(update.status().toUpperCase());
            deliveryLog.setStatus(newStatus);
            if (update.errorMessage() != null) {
                deliveryLog.setErrorMessage(update.errorMessage());
            }
            logRepo.save(deliveryLog);
            return ResponseEntity.ok(Map.of("status", "UPDATED", "newStatus", newStatus));
        } catch (IllegalArgumentException e) {
            log.error("Unknown status value in webhook: {}", update.status());
            return ResponseEntity.badRequest().body(Map.of("error", "Invalid status value: " + update.status()));
        }
    }

    private boolean verifyWebhookCredentials(String webhookSecret, String webhookSignature) {
        if (configuredWebhookSecret == null || configuredWebhookSecret.isBlank()) {
            return true;
        }
        String candidate = (webhookSecret != null && !webhookSecret.isBlank()) ? webhookSecret : webhookSignature;
        if (candidate == null || candidate.isBlank()) {
            return false;
        }
        return MessageDigest.isEqual(
                configuredWebhookSecret.getBytes(StandardCharsets.UTF_8),
                candidate.getBytes(StandardCharsets.UTF_8));
    }
}
