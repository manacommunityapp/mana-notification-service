package com.manacommunity.notification.controller;

import com.manacommunity.notification.dto.UserSmsPreferenceRequest;
import com.manacommunity.notification.domain.entity.UserSmsPreference;
import com.manacommunity.notification.domain.repository.UserSmsPreferenceRepository;
import com.manacommunity.notification.security.NotificationTenantSupport;
import com.manacommunity.notification.service.LoggedInUserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController("userSmsPreferenceController")
@RequestMapping({"/api/v1/me/sms-preferences", "/api/sms/preferences/me"})
@RequiredArgsConstructor
public class UserSmsPreferenceController {

    private final UserSmsPreferenceRepository preferenceRepository;
    private final LoggedInUserService loggedInUserService;

    @GetMapping
    public ResponseEntity<List<UserSmsPreference>> getPreferences(
            @AuthenticationPrincipal Object principal) {
        Long userId = NotificationTenantSupport.resolveUserId(principal);
        return ResponseEntity.ok(preferenceRepository.findByUserId(userId));
    }

    @PutMapping
    public ResponseEntity<UserSmsPreference> upsertPreference(
            @AuthenticationPrincipal Object principal,
            @Valid @RequestBody UserSmsPreferenceRequest request) {
        Long userId = NotificationTenantSupport.resolveUserId(principal);
        UserSmsPreference pref = preferenceRepository
                .findByUserIdAndNotificationType(userId, request.getNotificationType())
                .orElseGet(() -> UserSmsPreference.builder()
                        .userId(userId)
                        .notificationType(request.getNotificationType())
                        .build());
        pref.setSmsEnabled(request.isSmsEnabled());
        pref.setWhatsappEnabled(request.isWhatsappEnabled());
        if (request.getPreferredLanguage() != null) {
            pref.setPreferredLanguage(request.getPreferredLanguage());
        }
        return ResponseEntity.ok(preferenceRepository.save(pref));
    }
}
