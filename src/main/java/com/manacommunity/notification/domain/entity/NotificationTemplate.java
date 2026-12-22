package com.manacommunity.notification.domain.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;

/**
 * Custom or default notification/email template definition per community.
 */
@Entity
@Table(name = "notification_templates", indexes = {
        @Index(name = "idx_tpl_community_code", columnList = "community_id, code", unique = true)
})
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotificationTemplate {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "community_id", nullable = false)
    private Long communityId;

    /** Unique template identifier code (e.g. TOURNAMENT_ANNOUNCEMENT). */
    @Column(name = "code", nullable = false, length = 80)
    private String code;

    @Column(name = "name", nullable = false, length = 160)
    private String name;

    @Column(name = "subject_template", nullable = false, length = 255)
    private String subjectTemplate;

    /** HTML template content (Thymeleaf or raw HTML with {{placeholders}}). */
    @Column(name = "html_content", columnDefinition = "TEXT", nullable = false)
    private String htmlContent;

    /** Plain text body alternative. */
    @Column(name = "text_content", columnDefinition = "TEXT")
    private String textContent;

    /** GrapesJS visual editor layout state JSON. */
    @Column(name = "layout_json", columnDefinition = "TEXT")
    private String layoutJson;

    @Column(name = "status", nullable = false, length = 20)
    @Enumerated(EnumType.STRING)
    @Builder.Default
    private TemplateStatus status = TemplateStatus.ACTIVE;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private Instant updatedAt;

    public enum TemplateStatus {
        DRAFT, ACTIVE, REVIEW, ARCHIVED
    }
}
