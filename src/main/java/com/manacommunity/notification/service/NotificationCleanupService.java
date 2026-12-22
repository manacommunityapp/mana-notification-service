package com.manacommunity.notification.service;

import com.manacommunity.notification.domain.repository.NotificationDeliveryLogRepository;
import com.manacommunity.notification.domain.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationCleanupService {

    private final NotificationRepository notificationRepo;
    private final NotificationDeliveryLogRepository logRepo;

    /**
     * Daily cleanup job at 02:00 AM UTC.
     * Removes in-app notifications older than 90 days and delivery logs older than 180 days.
     */
    @Scheduled(cron = "0 0 2 * * *", zone = "UTC")
    @Transactional
    public void cleanupOldNotifications() {
        Instant notifCutoff = Instant.now().minus(90, ChronoUnit.DAYS);
        int deletedNotifs = notificationRepo.deleteExpired(notifCutoff);

        Instant logCutoff = Instant.now().minus(180, ChronoUnit.DAYS);
        int deletedLogs = logRepo.deleteByCreatedAtBefore(logCutoff);

        log.info("Cleanup job complete: deleted {} old notifications and {} old delivery logs", deletedNotifs, deletedLogs);
    }
}
