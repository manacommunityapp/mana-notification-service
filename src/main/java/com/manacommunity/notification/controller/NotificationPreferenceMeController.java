package com.manacommunity.notification.controller;
import com.manacommunity.notification.service.NotificationPreferenceService;
import com.manacommunity.notification.dto.NotificationDtos.*;

import com.manacommunity.notification.domain.entity.UserNotificationPreference;
import com.manacommunity.notification.domain.repository.UserNotificationPreferenceRepository;
import com.manacommunity.notification.dto.NotificationDtos.NotificationPreferenceDto;
import com.manacommunity.notification.dto.NotificationDtos.NotificationPreferenceUpdateRequest;
import com.manacommunity.notification.security.NotificationTenantSupport;
import com.manacommunity.notification.service.LoggedInUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController("notificationPreferenceMeController")
@RequestMapping({"/api/v1/me/notification-preferences", "/v1/me/notification-preferences", "/api/api/v1/me/notification-preferences", "/api/me/notification-preferences", "/me/notification-preferences"})
@RequiredArgsConstructor
public class NotificationPreferenceMeController {

    private final NotificationPreferenceService preferenceService;
    private final LoggedInUserService loggedInUserService;

    @Autowired(required = false)
    private UserNotificationPreferenceRepository unifiedPreferenceRepository;

    @GetMapping
    public ResponseEntity<List<NotificationPreferenceDto>> getMyPreferences(
            @AuthenticationPrincipal Object principal) {
        Long userId = NotificationTenantSupport.resolveUserId(principal);
        return ResponseEntity.ok(preferenceService.getPreferencesForUser(userId));
    }

    @PutMapping
    public ResponseEntity<NotificationPreferenceDto> updateMyPreference(
            @RequestBody NotificationPreferenceUpdateRequest request,
            @AuthenticationPrincipal Object principal) {
        Long userId = NotificationTenantSupport.resolveUserId(principal);
        return ResponseEntity.ok(preferenceService.updatePreference(userId, request));
    }

    /**
     * Authoritative unified preference endpoint keyed solely by (communityId, userId)
     * with no foreign-key dependency on app_user.
     */
    @GetMapping("/channels")
    public ResponseEntity<UserNotificationPreference> getMyUnifiedChannels(
            @RequestParam(required = false) Long communityId,
            @AuthenticationPrincipal Object principal,
            Authentication auth) {
        Long userId = NotificationTenantSupport.resolveUserId(principal);
        Long scopedCommunityId = NotificationTenantSupport.resolveCommunityId(auth, principal, communityId);
        if (unifiedPreferenceRepository == null || scopedCommunityId == null) {
            return ResponseEntity.ok(UserNotificationPreference.builder()
                    .communityId(scopedCommunityId != null ? scopedCommunityId : 0L)
                    .userId(userId)
                    .build());
        }
        UserNotificationPreference pref = unifiedPreferenceRepository
                .findByCommunityIdAndUserId(scopedCommunityId, userId)
                .orElseGet(() -> UserNotificationPreference.builder()
                        .communityId(scopedCommunityId)
                        .userId(userId)
                        .build());
        return ResponseEntity.ok(pref);
    }

    @PutMapping("/channels")
    public ResponseEntity<UserNotificationPreference> updateMyUnifiedChannels(
            @RequestParam(required = false) Long communityId,
            @RequestBody Map<String, Boolean> updates,
            @AuthenticationPrincipal Object principal,
            Authentication auth) {
        Long userId = NotificationTenantSupport.resolveUserId(principal);
        Long scopedCommunityId = NotificationTenantSupport.resolveCommunityId(auth, principal, communityId);
        if (scopedCommunityId == null) {
            throw new IllegalArgumentException("communityId claim or header is required for unified notification preferences");
        }
        UserNotificationPreference pref = unifiedPreferenceRepository
                .findByCommunityIdAndUserId(scopedCommunityId, userId)
                .orElseGet(() -> UserNotificationPreference.builder()
                        .communityId(scopedCommunityId)
                        .userId(userId)
                        .build());
        if (updates != null) {
            if (updates.containsKey("emailEnabled")) pref.setEmailEnabled(Boolean.TRUE.equals(updates.get("emailEnabled")));
            if (updates.containsKey("inAppEnabled")) pref.setInAppEnabled(Boolean.TRUE.equals(updates.get("inAppEnabled")));
            if (updates.containsKey("pushEnabled")) pref.setPushEnabled(Boolean.TRUE.equals(updates.get("pushEnabled")));
            if (updates.containsKey("smsEnabled")) pref.setSmsEnabled(Boolean.TRUE.equals(updates.get("smsEnabled")));
            if (updates.containsKey("marketplaceAlerts")) pref.setMarketplaceAlerts(Boolean.TRUE.equals(updates.get("marketplaceAlerts")));
            if (updates.containsKey("sportsUpdates")) pref.setSportsUpdates(Boolean.TRUE.equals(updates.get("sportsUpdates")));
            if (updates.containsKey("eventReminders")) pref.setEventReminders(Boolean.TRUE.equals(updates.get("eventReminders")));
            if (updates.containsKey("communityPosts")) pref.setCommunityPosts(Boolean.TRUE.equals(updates.get("communityPosts")));
            if (updates.containsKey("adminAlerts")) pref.setAdminAlerts(Boolean.TRUE.equals(updates.get("adminAlerts")));
            if (updates.containsKey("weeklyDigest")) pref.setWeeklyDigest(Boolean.TRUE.equals(updates.get("weeklyDigest")));
        }
        return ResponseEntity.ok(unifiedPreferenceRepository.save(pref));
    }
}
