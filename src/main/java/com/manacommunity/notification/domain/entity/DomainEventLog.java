package com.manacommunity.notification.domain.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "domain_event_logs", uniqueConstraints = {
    @UniqueConstraint(name = "uq_event_id_type", columnNames = {"event_id", "event_type"})
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DomainEventLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "event_id", length = 128, nullable = false)
    private String eventId;

    @Column(name = "event_type", length = 64, nullable = false)
    private String eventType;

    @Column(name = "community_id", nullable = false)
    private Long communityId;

    @Column(name = "target_user_id")
    private Long targetUserId;

    @Column(name = "entity_type", length = 64)
    private String entityType;

    @Column(name = "entity_id", length = 64)
    private String entityId;

    @Column(name = "status", length = 32, nullable = false)
    private String status; // INGESTED, DISPATCHED, PROCESSED

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;
}
