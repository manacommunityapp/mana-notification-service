package com.manacommunity.notification.domain.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "notification_dead_letter_queue")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotificationDeadLetter {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "event_id", length = 128)
    private String eventId;

    @Column(name = "community_id", nullable = false)
    private Long communityId;

    @Column(name = "user_id")
    private Long userId;

    @Column(name = "channel", length = 30, nullable = false)
    private String channel;

    @Column(name = "recipient", length = 255)
    private String recipient;

    @Column(name = "payload_json", columnDefinition = "TEXT", nullable = false)
    private String payloadJson;

    @Column(name = "failure_reason", columnDefinition = "TEXT")
    private String failureReason;

    @Builder.Default
    @Column(name = "retry_count", nullable = false)
    private Integer retryCount = 0;

    @Builder.Default
    @Column(name = "last_attempt_at", nullable = false)
    private LocalDateTime lastAttemptAt = LocalDateTime.now();

    @Builder.Default
    @Column(name = "resolved", nullable = false)
    private Boolean resolved = false;

    @Column(name = "resolved_at")
    private LocalDateTime resolvedAt;

    @Column(name = "resolution_notes", columnDefinition = "TEXT")
    private String resolutionNotes;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;
}
