package com.manacommunity.notification.domain.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;

/**
 * User notification channel preferences and opt-out rules.
 */
@Entity
@Table(name = "user_notification_preferences", indexes = {
        @Index(name = "idx_user_pref", columnList = "community_id, user_id", unique = true)
})
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserNotificationPreference {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "community_id", nullable = false)
    private Long communityId;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Builder.Default
    @Column(name = "email_enabled", nullable = false)
    private boolean emailEnabled = true;

    @Builder.Default
    @Column(name = "in_app_enabled", nullable = false)
    private boolean inAppEnabled = true;

    @Builder.Default
    @Column(name = "push_enabled", nullable = false)
    private boolean pushEnabled = true;

    @Builder.Default
    @Column(name = "sms_enabled", nullable = false)
    private boolean smsEnabled = true;

    @Builder.Default
    @Column(name = "sports_updates", nullable = false)
    private boolean sportsUpdates = true;

    @Builder.Default
    @Column(name = "event_reminders", nullable = false)
    private boolean eventReminders = true;

    @Builder.Default
    @Column(name = "community_posts", nullable = false)
    private boolean communityPosts = true;

    @Builder.Default
    @Column(name = "marketplace_alerts", nullable = false)
    private boolean marketplaceAlerts = true;

    @Builder.Default
    @Column(name = "job_alerts", nullable = false)
    private boolean jobAlerts = true;

    @Builder.Default
    @Column(name = "admin_alerts", nullable = false)
    private boolean adminAlerts = true;

    @Builder.Default
    @Column(name = "weekly_digest", nullable = false)
    private boolean weeklyDigest = true;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private Instant updatedAt;
}
