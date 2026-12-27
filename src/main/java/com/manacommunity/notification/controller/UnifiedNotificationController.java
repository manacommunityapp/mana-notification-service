package com.manacommunity.notification.controller;
import com.manacommunity.notification.domain.entity.NotificationAuditLog;
import com.manacommunity.notification.domain.repository.NotificationAuditLogRepository;
import com.manacommunity.notification.service.UnifiedNotificationService;

import com.manacommunity.notification.dto.NotificationDtos.*;
import com.manacommunity.notification.engine.NotificationRule;
import com.manacommunity.notification.event.DomainEvent;
import com.manacommunity.common.user.model.AppUser;
import com.manacommunity.notification.security.NotificationTenantSupport;
import com.manacommunity.notification.service.LoggedInUserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController("unifiedNotificationController")
@RequestMapping("/api/notifications/orchestrator")
@RequiredArgsConstructor
public class UnifiedNotificationController {

    private final UnifiedNotificationService notificationService;
    private final LoggedInUserService loggedInUserService;

    @PostMapping("/dispatch")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN','COMMUNITY_ADMIN','INTERNAL_SERVICE')")
    public ResponseEntity<UnifiedNotificationResult> dispatch(
            @Valid @RequestBody UnifiedNotificationRequest request,
            @AuthenticationPrincipal Object principal,
            Authentication auth) {
        if (!NotificationTenantSupport.isSuperOrInternal(auth, principal)) {
            verifyRecipient(auth, principal, request.getRecipientUserId());
        }
        return ResponseEntity.ok(notificationService.orchestrate(request));
    }

    @PostMapping("/events")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN','COMMUNITY_ADMIN','INTERNAL_SERVICE')")
    public ResponseEntity<List<UnifiedNotificationResult>> handleDomainEvent(
            @Valid @RequestBody DomainEvent event,
            @AuthenticationPrincipal Object principal,
            Authentication auth) {
        if (!NotificationTenantSupport.isSuperOrInternal(auth, principal)) {
            // An admin alerts their own society only; naming another one is refused.
            event.setCommunityId(NotificationTenantSupport.resolveCommunityId(auth, principal, event.getCommunityId()));
            verifyRecipient(auth, principal, event.getDirectRecipientUserId());
            if (event.getTargetType() == null || "DIRECT_USER".equalsIgnoreCase(event.getTargetType())) {
                verifyRecipient(auth, principal, numeric(event.getTargetId()));
            }
        }
        return ResponseEntity.ok(notificationService.handleDomainEvent(event));
    }

    private void verifyRecipient(Authentication auth, Object principal, Long recipientId) {
        if (recipientId == null) {
            return;
        }
        loggedInUserService.findUserById(recipientId).ifPresent(target -> {
            Long targetComm = target.getCommunity() != null ? target.getCommunity().getId() : null;
            NotificationTenantSupport.verifySameCommunity(auth, principal, targetComm, "NotificationRecipient");
        });
    }

    private static Long numeric(String id) {
        try {
            return id == null ? null : Long.valueOf(id.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    @PostMapping("/retry/{auditLogId}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN','COMMUNITY_ADMIN','INTERNAL_SERVICE')")
    public ResponseEntity<UnifiedNotificationResult> retryDelivery(@PathVariable Long auditLogId) {
        return ResponseEntity.ok(notificationService.retryDelivery(auditLogId));
    }

    @GetMapping("/rules")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN','COMMUNITY_ADMIN','INTERNAL_SERVICE')")
    public ResponseEntity<List<NotificationRule>> getRules() {
        return ResponseEntity.ok(notificationService.getNotificationRules());
    }

    @GetMapping("/logs")
    public ResponseEntity<Page<NotificationAuditLog>> getMyAuditLogs(
            @AuthenticationPrincipal Object principal,
            @PageableDefault(size = 20) Pageable pageable) {
        Long userId = NotificationTenantSupport.resolveUserId(principal);
        return ResponseEntity.ok(notificationService.getAuditLogsForUser(userId, pageable));
    }
}
