package com.manacommunity.notification.controller;

import com.manacommunity.notification.domain.entity.NotificationTemplate;
import com.manacommunity.notification.domain.repository.NotificationTemplateRepository;
import com.manacommunity.notification.security.NotificationTenantSupport;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Templates", description = "Admin Email & Message Template Management")
@RestController
@RequestMapping("/api/notifications/templates")
@PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN','COMMUNITY_ADMIN')")
@RequiredArgsConstructor
public class EmailTemplateController {

    private final NotificationTemplateRepository repo;

    @Operation(summary = "List all custom templates for community")
    @GetMapping
    public ResponseEntity<List<NotificationTemplate>> list(
            @RequestParam(required = false) Long communityId,
            @AuthenticationPrincipal Object principal,
            Authentication auth) {
        Long resolvedCommunityId = NotificationTenantSupport.resolveCommunityId(auth, principal, communityId);
        return ResponseEntity.ok(repo.findByCommunityIdOrderByCodeAsc(resolvedCommunityId));
    }

    @Operation(summary = "Get custom template by code")
    @GetMapping("/{code}")
    public ResponseEntity<NotificationTemplate> getByCode(
            @RequestParam(required = false) Long communityId,
            @PathVariable String code,
            @AuthenticationPrincipal Object principal,
            Authentication auth) {
        Long resolvedCommunityId = NotificationTenantSupport.resolveCommunityId(auth, principal, communityId);
        return repo.findByCommunityIdAndCode(resolvedCommunityId, code)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @Operation(summary = "Create or update custom template")
    @PostMapping
    public ResponseEntity<NotificationTemplate> save(
            @RequestBody NotificationTemplate tpl,
            @AuthenticationPrincipal Object principal,
            Authentication auth) {
        Long resolvedCommunityId = NotificationTenantSupport.resolveCommunityId(auth, principal, tpl.getCommunityId());
        tpl.setCommunityId(resolvedCommunityId);
        return ResponseEntity.status(HttpStatus.CREATED).body(repo.save(tpl));
    }

    @Operation(summary = "Delete custom template")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
            @PathVariable Long id,
            @AuthenticationPrincipal Object principal,
            Authentication auth) {
        NotificationTemplate existing = repo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Template not found: " + id));
        NotificationTenantSupport.verifySameCommunity(auth, principal, existing.getCommunityId(), "NotificationTemplate");
        repo.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}
