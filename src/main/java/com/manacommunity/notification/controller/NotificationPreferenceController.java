package com.manacommunity.notification.controller;
import com.manacommunity.notification.service.NotificationPreferenceService;
import com.manacommunity.notification.dto.NotificationDtos.*;

import com.manacommunity.notification.dto.NotificationDtos.NotificationPreferenceDto;
import com.manacommunity.notification.dto.NotificationDtos.NotificationPreferenceUpdateRequest;
import com.manacommunity.notification.security.NotificationTenantSupport;
import com.manacommunity.notification.service.LoggedInUserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController("orchestratorNotificationPreferenceController")
@RequestMapping("/api/v1/notifications/preferences")
@RequiredArgsConstructor
public class NotificationPreferenceController {

    private final NotificationPreferenceService preferenceService;
    private final LoggedInUserService loggedInUserService;

    @GetMapping("/{userId}")
    public ResponseEntity<List<NotificationPreferenceDto>> getPreferences(
            @PathVariable Long userId,
            @AuthenticationPrincipal Object principal,
            Authentication auth) {
        assertUserAccess(userId, principal, auth);
        List<NotificationPreferenceDto> prefs = preferenceService.getPreferencesForUser(userId);
        return ResponseEntity.ok(prefs);
    }

    @PutMapping("/{userId}")
    public ResponseEntity<NotificationPreferenceDto> updatePreference(
            @PathVariable Long userId,
            @Valid @RequestBody NotificationPreferenceUpdateRequest request,
            @AuthenticationPrincipal Object principal,
            Authentication auth) {
        assertUserAccess(userId, principal, auth);
        NotificationPreferenceDto updated = preferenceService.updatePreference(userId, request);
        return ResponseEntity.ok(updated);
    }

    private void assertUserAccess(Long userId, Object principal, Authentication auth) {
        Long callerId = NotificationTenantSupport.resolveUserId(principal);
        if (userId.equals(callerId)) {
            return;
        }
        if (NotificationTenantSupport.isSuperOrInternal(auth, principal)) {
            return;
        }
        if (NotificationTenantSupport.isCommunityAdminOrAbove(auth, principal)) {
            loggedInUserService.findUserById(userId).ifPresent(target -> {
                Long targetComm = target.getCommunity() != null ? target.getCommunity().getId() : null;
                NotificationTenantSupport.verifySameCommunity(auth, principal, targetComm, "NotificationPreference");
            });
            return;
        }
        throw new AccessDeniedException("You may only access your own notification preferences.");
    }
}
