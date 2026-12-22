package com.manacommunity.notification.service;

import com.manacommunity.notification.dto.NotificationItemResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class WebSocketDispatcherService {

    private final SimpMessagingTemplate messagingTemplate;

    @Async
    public void pushToUser(Long userId, NotificationItemResponse payload) {
        try {
            messagingTemplate.convertAndSendToUser(
                    userId.toString(), "/queue/notifications", payload);
            log.debug("Sent STOMP notification to user {}", userId);
        } catch (Exception ex) {
            log.warn("Failed to push STOMP notification to user {}: {}", userId, ex.getMessage());
        }
    }

    @Async
    public void broadcastToCommunity(Long communityId, NotificationItemResponse payload) {
        try {
            messagingTemplate.convertAndSend(
                    "/topic/community/" + communityId + "/notifications", payload);
            log.debug("Broadcast STOMP notification to community {}", communityId);
        } catch (Exception ex) {
            log.warn("Failed to broadcast STOMP notification to community {}: {}", communityId, ex.getMessage());
        }
    }
}
