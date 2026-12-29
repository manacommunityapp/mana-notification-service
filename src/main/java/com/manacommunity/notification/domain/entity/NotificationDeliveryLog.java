package com.manacommunity.notification.domain.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;

/**
 * Audit log record for message delivery across all channels (Email, Push, SMS, WebSocket).
 */
@Entity
@Table(name = "notification_delivery_logs", indexes = {
        @Index(name = "idx_log_user",      columnList = "user_id"),
        @Index(name = "idx_log_channel",   columnList = "channel"),
        @Index(name = "idx_log_status",    columnList = "status"),
        @Index(name = "idx_log_created",   columnList = "created_at")
})
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotificationDeliveryLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "community_id", nullable = false)
    private Long communityId;

    @Column(name = "user_id")
    private Long userId;

    @Column(name = "recipient", nullable = false, length = 255)
    private String recipient; // email, phone, FCM token, or userId

    @Column(name = "channel", nullable = false, length = 20)
    @Enumerated(EnumType.STRING)
    private DeliveryChannel channel;

    @Column(name = "template_code", length = 80)
    private String templateCode;

    @Column(name = "subject", length = 255)
    private String subject;

    @Column(name = "status", nullable = false, length = 20)
    @Enumerated(EnumType.STRING)
    private DeliveryStatus status;

    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;

    @Column(name = "provider_message_id", length = 255)
    private String providerMessageId;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    public enum DeliveryChannel {
        EMAIL, IN_APP, WEBSOCKET, PUSH_FCM, SMS
    }

    public enum DeliveryStatus {
        QUEUED, SENT, DELIVERED, FAILED, BOUNCED, SKIPPED_DISABLED
    }
}
