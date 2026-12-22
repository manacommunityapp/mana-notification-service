package com.manacommunity.notification.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.manacommunity.notification.domain.entity.NotificationDeadLetter;
import com.manacommunity.notification.domain.repository.NotificationDeadLetterRepository;
import com.manacommunity.notification.dto.DomainEventIngestRequest;
import com.manacommunity.notification.security.NotificationTenantSupport;
import com.manacommunity.notification.service.NotificationOrchestratorService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.Map;

@Tag(name = "Dead Letter Queue (DLQ)", description = "Operations & Replay for Failed Deliveries")
@Slf4j
@RestController
@RequestMapping("/api/notifications/dlq")
@PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN','COMMUNITY_ADMIN')")
@RequiredArgsConstructor
public class DeadLetterQueueController {

    private final NotificationDeadLetterRepository dlqRepository;
    private final NotificationOrchestratorService orchestratorService;
    private final ObjectMapper objectMapper;

    @Operation(summary = "List DLQ records by community")
    @GetMapping
    public ResponseEntity<Page<NotificationDeadLetter>> getDlqRecords(
            @RequestParam(required = false) Long communityId,
            @RequestParam(required = false) Boolean resolved,
            Pageable pageable,
            @AuthenticationPrincipal Object principal,
            Authentication auth) {
        Long resolvedCommunityId = NotificationTenantSupport.resolveCommunityId(auth, principal, communityId);
        Page<NotificationDeadLetter> page = (resolved != null)
                ? dlqRepository.findByCommunityIdAndResolved(resolvedCommunityId, resolved, pageable)
                : dlqRepository.findByCommunityId(resolvedCommunityId, pageable);
        return ResponseEntity.ok(page);
    }

    @Operation(summary = "Count unresolved DLQ records")
    @GetMapping("/count")
    public ResponseEntity<Map<String, Object>> countUnresolved(
            @RequestParam(required = false) Long communityId,
            @AuthenticationPrincipal Object principal,
            Authentication auth) {
        Long resolvedCommunityId = NotificationTenantSupport.resolveCommunityId(auth, principal, communityId);
        long count = dlqRepository.countByCommunityIdAndResolved(resolvedCommunityId, false);
        return ResponseEntity.ok(Map.of("communityId", resolvedCommunityId, "unresolvedCount", count));
    }

    @Operation(summary = "Retry / replay a DLQ entry")
    @PostMapping("/{id}/retry")
    public ResponseEntity<Map<String, Object>> retryDlqEntry(
            @PathVariable Long id,
            @RequestParam(required = false) String notes,
            @AuthenticationPrincipal Object principal,
            Authentication auth) {
        NotificationDeadLetter dlqEntry = dlqRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("DLQ record not found: " + id));
        NotificationTenantSupport.verifySameCommunity(auth, principal, dlqEntry.getCommunityId(), "NotificationDeadLetter");

        dlqEntry.setRetryCount(dlqEntry.getRetryCount() + 1);
        dlqEntry.setLastAttemptAt(LocalDateTime.now());

        try {
            // Attempt re-dispatching if payload is a DomainEventIngestRequest
            DomainEventIngestRequest req = objectMapper.readValue(dlqEntry.getPayloadJson(), DomainEventIngestRequest.class);
            Map<String, Object> result = orchestratorService.processDomainEvent(req);

            dlqEntry.setResolved(true);
            dlqEntry.setResolvedAt(LocalDateTime.now());
            dlqEntry.setResolutionNotes("Manual retry successful: " + (notes != null ? notes : ""));
            dlqRepository.save(dlqEntry);

            return ResponseEntity.ok(Map.of("status", "REPLAYED", "result", result));
        } catch (Exception e) {
            dlqEntry.setFailureReason("Retry failed: " + e.getMessage());
            dlqRepository.save(dlqEntry);
            log.error("Manual DLQ replay failed for id {}: {}", id, e.getMessage());
            return ResponseEntity.status(500).body(Map.of("status", "REPLAY_FAILED", "error", e.getMessage()));
        }
    }

    @Operation(summary = "Resolve or dismiss a DLQ record without replay")
    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, Object>> resolveDlqEntry(
            @PathVariable Long id,
            @RequestParam(required = false) String notes,
            @AuthenticationPrincipal Object principal,
            Authentication auth) {
        NotificationDeadLetter dlqEntry = dlqRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("DLQ record not found: " + id));
        NotificationTenantSupport.verifySameCommunity(auth, principal, dlqEntry.getCommunityId(), "NotificationDeadLetter");

        dlqEntry.setResolved(true);
        dlqEntry.setResolvedAt(LocalDateTime.now());
        dlqEntry.setResolutionNotes("Dismissed by operator: " + (notes != null ? notes : ""));
        dlqRepository.save(dlqEntry);

        return ResponseEntity.ok(Map.of("status", "RESOLVED", "id", id));
    }
}
