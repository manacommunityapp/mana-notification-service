package com.manacommunity.notification.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "notification")
public record NotificationProperties(
        boolean enabled,
        Mail mail,
        Fcm fcm
) {
    public record Mail(
            boolean enabled,
            String from,
            String fromName,
            String baseUrl,
            String recipientMode, // NONE, REDIRECT, CC
            String defaultRecipient
    ) {}

    public record Fcm(
            boolean enabled,
            String credentialsPath
    ) {}
}
