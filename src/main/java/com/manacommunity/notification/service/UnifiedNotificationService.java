package com.manacommunity.notification.service;
import com.manacommunity.notification.domain.entity.NotificationAuditLog;

import com.manacommunity.notification.dto.NotificationDtos.*;
import com.manacommunity.notification.engine.NotificationRule;
import com.manacommunity.notification.event.DomainEvent;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface UnifiedNotificationService {

    UnifiedNotificationResult orchestrate(UnifiedNotificationRequest request);

    List<UnifiedNotificationResult> handleDomainEvent(DomainEvent event);

    UnifiedNotificationResult retryDelivery(Long auditLogId);

    List<NotificationRule> getNotificationRules();

    Page<NotificationAuditLog> getAuditLogsForUser(Long userId, Pageable pageable);
}
