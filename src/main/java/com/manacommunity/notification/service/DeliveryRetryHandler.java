package com.manacommunity.notification.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.manacommunity.notification.domain.entity.NotificationDeadLetter;
import com.manacommunity.notification.domain.repository.NotificationDeadLetterRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Random;
import java.util.concurrent.Callable;

/**
 * Handles retry execution with exponential backoff and jitter.
 * Routes persistent or unrecoverable delivery failures into the Dead Letter Queue.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DeliveryRetryHandler {

    private final NotificationDeadLetterRepository dlqRepo;
    private final ObjectMapper objectMapper;
    private final Random random = new Random();

    private static final int MAX_RETRIES = 3;
    private static final long INITIAL_BACKOFF_MS = 1000L; // 1s
    private static final long MAX_BACKOFF_MS = 5000L;     // 5s

    public <T> T executeWithRetry(
            String channel,
            String eventId,
            Long communityId,
            Long userId,
            String recipient,
            Object payload,
            Callable<T> action
    ) throws Exception {
        int attempt = 0;
        Exception lastException = null;

        while (attempt < MAX_RETRIES) {
            try {
                return action.call();
            } catch (Exception ex) {
                attempt++;
                lastException = ex;
                log.warn("[{}] Delivery attempt {} failed for recipient '{}' (Event: {}): {}",
                        channel, attempt, recipient, eventId, ex.getMessage());

                if (attempt < MAX_RETRIES) {
                    long backoff = calculateBackoff(attempt);
                    try {
                        Thread.sleep(backoff);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        throw ie;
                    }
                }
            }
        }

        // Exhausted retries -> Record into DLQ
        log.error("[{}] Max retries reached for event {}. Moving to Dead Letter Queue.", channel, eventId, lastException);
        saveToDlq(channel, eventId, communityId, userId, recipient, payload, lastException, attempt);
        throw lastException;
    }

    public void saveToDlq(
            String channel,
            String eventId,
            Long communityId,
            Long userId,
            String recipient,
            Object payload,
            Throwable failure,
            int retryCount
    ) {
        String payloadJson;
        try {
            payloadJson = payload instanceof String ? (String) payload : objectMapper.writeValueAsString(payload);
        } catch (Exception e) {
            payloadJson = String.valueOf(payload);
        }

        String failureReason = failure != null
                ? failure.getClass().getSimpleName() + ": " + failure.getMessage()
                : "Max retries exceeded without exception message";

        NotificationDeadLetter dlqEntry = NotificationDeadLetter.builder()
                .channel(channel)
                .eventId(eventId)
                .communityId(communityId != null ? communityId : 0L)
                .userId(userId)
                .recipient(recipient)
                .payloadJson(payloadJson)
                .failureReason(failureReason)
                .retryCount(retryCount)
                .lastAttemptAt(LocalDateTime.now())
                .resolved(false)
                .build();

        dlqRepo.save(dlqEntry);
        log.info("Dead letter record saved for event '{}' [DLQ ID: {}]", eventId, dlqEntry.getId());
    }

    private long calculateBackoff(int attempt) {
        long exponential = INITIAL_BACKOFF_MS * (1L << (attempt - 1));
        long capped = Math.min(exponential, MAX_BACKOFF_MS);
        long jitter = random.nextInt(300); // 0 to 300ms random jitter
        return capped + jitter;
    }
}
