package com.manacommunity.notification.engine;

import com.manacommunity.notification.domain.enums.NotificationEnums.*;
import com.manacommunity.notification.event.DomainEventType;
import lombok.*;

import java.util.List;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotificationRule {
    private String ruleId;
    private DomainEventType eventType;
    private NotificationCategory category;
    private NotificationPriority defaultPriority;
    private DeliveryStrategy defaultStrategy;
    private List<NotificationChannel> defaultChannels;
    private String titleTemplate;
    private String bodyTemplate;
    private String defaultTargetType;
    private String actionUrlTemplate;
}
