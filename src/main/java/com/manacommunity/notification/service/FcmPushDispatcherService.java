package com.manacommunity.notification.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class FcmPushDispatcherService {

    @Async
    public void sendPush(Long userId, String title, String body, String actionUrl) {
        // Log FCM push dispatch (Firebase Admin SDK stub)
        log.info("FCM Push dispatched to user {} [title='{}', url='{}']", userId, title, actionUrl);
    }
}
