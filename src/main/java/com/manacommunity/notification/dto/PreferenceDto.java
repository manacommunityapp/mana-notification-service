package com.manacommunity.notification.dto;

public record PreferenceDto(
        Long communityId,
        Long userId,
        boolean emailEnabled,
        boolean inAppEnabled,
        boolean pushEnabled,
        boolean smsEnabled,
        boolean sportsUpdates,
        boolean eventReminders,
        boolean communityPosts,
        boolean marketplaceAlerts,
        boolean jobAlerts,
        boolean adminAlerts,
        boolean weeklyDigest
) {}
