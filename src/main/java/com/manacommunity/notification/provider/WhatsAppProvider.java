package com.manacommunity.notification.provider;

import com.manacommunity.notification.dto.NotificationDtos.WhatsAppTemplateRequest;
import com.manacommunity.notification.dto.NotificationDtos.WhatsAppTemplateResponse;

public interface WhatsAppProvider {
    WhatsAppTemplateResponse sendTemplateMessage(WhatsAppTemplateRequest request);
}
