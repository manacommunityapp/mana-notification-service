package com.manacommunity.notification.controller;

import com.manacommunity.notification.domain.entity.Notification.NotificationCategory;
import com.manacommunity.notification.dto.*;
import com.manacommunity.notification.security.NotificationTenantSupport;
import com.manacommunity.notification.service.EmailDispatcherService;
import com.manacommunity.notification.service.NotificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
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
import java.util.Map;

@Tag(name = "Notifications", description = "In-App Notification Inbox & Multi-Channel Dispatch")
@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;
    private final EmailDispatcherService emailDispatcher;

    @Operation(summary = "Get user in-app notification inbox feed (paginated)")
    @GetMapping
    public ResponseEntity<Page<NotificationItemResponse>> getNotifications(
            @RequestParam(required = false) NotificationCategory category,
            @AuthenticationPrincipal Object principal,
            @PageableDefault(size = 20) Pageable pageable) {

        Long userId = NotificationTenantSupport.resolveUserId(principal);
        return ResponseEntity.ok(
                notificationService.getNotifications(userId, category, pageable));
    }

    @Operation(summary = "Get unread notification count badge")
    @GetMapping("/count")
    public ResponseEntity<Map<String, Long>> getUnreadCount(
            @AuthenticationPrincipal Object principal) {

        Long userId = NotificationTenantSupport.resolveUserId(principal);
        long count = notificationService.getUnreadCount(userId);
        return ResponseEntity.ok(Map.of("count", count));
    }

    @Operation(summary = "Mark specific notifications as read")
    @PutMapping("/read")
    public ResponseEntity<Map<String, Integer>> markAsRead(
            @RequestBody Map<String, List<Long>> req,
            @AuthenticationPrincipal Object principal) {

        Long userId = NotificationTenantSupport.resolveUserId(principal);
        List<Long> ids = req.get("notificationIds");
        int updated = notificationService.markAsRead(userId, ids);
        return ResponseEntity.ok(Map.of("updated", updated));
    }

    @Operation(summary = "Mark all notifications as read")
    @PutMapping("/read-all")
    public ResponseEntity<Map<String, Integer>> markAllAsRead(
            @AuthenticationPrincipal Object principal) {

        Long userId = NotificationTenantSupport.resolveUserId(principal);
        int updated = notificationService.markAllAsRead(userId);
        return ResponseEntity.ok(Map.of("updated", updated));
    }

    @Operation(summary = "Dismiss a notification")
    @PutMapping("/{id}/dismiss")
    public ResponseEntity<Map<String, Integer>> dismiss(
            @PathVariable Long id,
            @AuthenticationPrincipal Object principal) {

        Long userId = NotificationTenantSupport.resolveUserId(principal);
        int dismissed = notificationService.dismiss(userId, id);
        return ResponseEntity.ok(Map.of("dismissed", dismissed));
    }

    @Operation(summary = "Dismiss all notifications")
    @PutMapping("/dismiss-all")
    public ResponseEntity<Map<String, Integer>> dismissAll(
            @AuthenticationPrincipal Object principal) {

        Long userId = NotificationTenantSupport.resolveUserId(principal);
        int dismissed = notificationService.dismissAll(userId);
        return ResponseEntity.ok(Map.of("dismissed", dismissed));
    }

    @Operation(summary = "Dispatch multi-channel notification (Email, Push, STOMP WebSocket)")
    @PostMapping("/send")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN','COMMUNITY_ADMIN','INTERNAL_SERVICE')")
    public ResponseEntity<Map<String, String>> sendNotification(
            @Valid @RequestBody SendNotificationRequest req,
            @AuthenticationPrincipal Object principal,
            Authentication auth) {

        NotificationTenantSupport.verifySameCommunity(auth, principal, req.communityId(), "Notification");
        notificationService.dispatchNotification(req);
        return ResponseEntity.ok(Map.of("status", "DISPATCHED"));
    }

    @Operation(summary = "Direct email dispatch endpoint")
    @PostMapping("/email/send")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN','COMMUNITY_ADMIN','INTERNAL_SERVICE')")
    public ResponseEntity<Map<String, String>> sendEmail(
            @Valid @RequestBody SendEmailRequest req,
            @AuthenticationPrincipal Object principal,
            Authentication auth) {

        Long userId = NotificationTenantSupport.resolveUserId(principal);
        NotificationTenantSupport.verifySameCommunity(auth, principal, req.communityId(), "Notification");
        emailDispatcher.sendEmail(
                req.communityId(), userId, req.to(),
                req.templateCode(), req.subjectOverride(), req.variables());
        return ResponseEntity.ok(Map.of("status", "QUEUED"));
    }
}
