package com.manacommunity.notification;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

/**
 * Mana Community Notification Service
 *
 * <p>Microservice responsible for:
 * <ul>
 *   <li>Multi-channel message delivery (Email, In-App Inbox, STOMP WebSocket, FCM Push, SMS)</li>
 *   <li>Thymeleaf HTML rendering & GrapesJS custom email template compilation</li>
 *   <li>Multi-tenant email theme management (branding, headers/footers, colors)</li>
 *   <li>Per-user notification channel preferences & opt-out rules</li>
 *   <li>Real-time in-app notification inbox & badge counting</li>
 *   <li>Delivery audit trail logging & scheduled auto-cleanup</li>
 * </ul>
 */
@SpringBootApplication
@EnableCaching
@EnableAsync
@EnableScheduling
@ConfigurationPropertiesScan
@EntityScan(
        basePackages = {
                "com.manacommunity.notification",
                "com.manacommunity.common.user.model"
        },
        basePackageClasses = {
                com.manacommunity.common.model.AuditLog.class,
                com.manacommunity.common.model.Community.class,
                com.manacommunity.common.model.CommunityModule.class,
                com.manacommunity.common.model.Contact.class,
                com.manacommunity.common.model.Role.class,
                com.manacommunity.common.model.RolePermission.class
        }
)
@EnableJpaRepositories(basePackages = {
        "com.manacommunity.notification",
        "com.manacommunity.common.repository",
        "com.manacommunity.common.user.repository"
})
public class NotificationServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(NotificationServiceApplication.class, args);
    }
}
