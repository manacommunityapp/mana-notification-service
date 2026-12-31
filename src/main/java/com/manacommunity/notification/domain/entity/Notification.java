package com.manacommunity.notification.domain.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;

/**
 * Persistent in-app inbox notification entry per user.
 */
@Entity(name = "InboxNotification")
@Table(name = "notifications", indexes = {
        @Index(name = "idx_notif_user_read",      columnList = "user_id, is_read"),
        @Index(name = "idx_notif_user_created",   columnList = "user_id, created_at"),
        @Index(name = "idx_notif_community",      columnList = "community_id"),
        @Index(name = "idx_notif_ref",            columnList = "reference_type, reference_id"),
        @Index(name = "idx_notif_type",           columnList = "type")
})
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "community_id", nullable = false)
    private Long communityId;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "type", nullable = false, length = 60)
    @Enumerated(EnumType.STRING)
    private NotificationType type;

    @Column(name = "category", nullable = false, length = 30)
    @Enumerated(EnumType.STRING)
    private NotificationCategory category;

    @Column(name = "priority", nullable = false, length = 20)
    @Enumerated(EnumType.STRING)
    @Builder.Default
    private NotificationPriority priority = NotificationPriority.NORMAL;

    @Column(name = "title", nullable = false, length = 255)
    private String title;

    @Column(name = "body", columnDefinition = "TEXT")
    private String body;

    @Column(name = "icon", length = 255)
    private String icon;

    @Column(name = "action_url", length = 1024)
    private String actionUrl;

    @Column(name = "reference_type", length = 50)
    private String referenceType;

    @Column(name = "reference_id")
    private Long referenceId;

    @Column(name = "is_read", nullable = false)
    @Builder.Default
    private boolean read = false;

    @Column(name = "read_at")
    private Instant readAt;

    @Column(name = "is_dismissed", nullable = false)
    @Builder.Default
    private boolean dismissed = false;

    @Column(name = "metadata_json", columnDefinition = "TEXT")
    private String metadataJson;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    // ─── Enums ───────────────────────────────────────────────────────────────

    public enum NotificationType {
        // Auth & System
        EMAIL_OTP, GENERAL, SYSTEM_ALERT,
        // Sports & Tournament Lifecycle
        TOURNAMENT_OPEN, TOURNAMENT_ANNOUNCEMENT, REGISTRATION_OPEN,
        REGISTRATION_RECEIVED, REGISTRATION_CONFIRMED, REGISTRATION_REJECTED, REGISTRATION_WITHDRAWN,
        SCHEDULE_PUBLISHED, SCHEDULE_UPDATED, MATCH_REMINDER, MATCH_RESULT_POSTED,
        WINNER_NOTIFICATION, TOURNAMENT_COMPLETED, PRIZE_DISTRIBUTION,
        // Teams & Auctions
        TEAM_CREATED, TEAM_ASSIGNED, CAPTAIN_NOMINATED, CAPTAIN_CONFIRMED,
        AUCTION_STARTED, AUCTION_COMPLETED, PLAYER_SOLD, BID_OUTBID,
        // Visitors & Events
        EVENT_UPDATED, EVENT_CANCELLED, VISITOR_PENDING, VISITOR_CHECK_IN
    }

    public enum NotificationCategory {
        GENERAL, SPORTS, FINANCE, COMMUNITY, RETAIL, EVENTS, AUCTION
    }

    public enum NotificationPriority {
        LOW, NORMAL, HIGH, URGENT
    }
}
