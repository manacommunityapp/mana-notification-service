package com.manacommunity.notification.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "notification.jwt")
public record JwtProperties(
        String secret,
        String issuer
) {}
