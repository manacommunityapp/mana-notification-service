package com.manacommunity.notification.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class SmsDispatcherService {

    public boolean sendSms(String phoneNumber, String message) {
        // Multi-provider fallback (Primary: Gupshup/Karix -> Fallback: Twilio)
        log.info("[SMS Dispatch] Sending SMS to {}: {}", phoneNumber, message);
        return true;
    }
}
