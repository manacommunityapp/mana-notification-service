package com.manacommunity.notification.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Map;

@Slf4j
@Service
public class WhatsAppDispatcherService {

    public boolean sendWhatsAppTemplate(String phoneNumber, String templateName, Map<String, String> variables) {
        log.info("[WhatsApp Dispatch] Dispatched template '{}' to {} with vars {}", templateName, phoneNumber, variables);
        return true;
    }

    public boolean sendWhatsApp(String phoneNumber, String message) {
        log.info("[WhatsApp Dispatch] Dispatched message to {}: {}", phoneNumber, message);
        return true;
    }
}
