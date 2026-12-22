package com.manacommunity.notification.dto;

import com.manacommunity.notification.domain.enums.MessageType;
import com.manacommunity.notification.domain.enums.SmsLanguage;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class SmsTemplateRequest {
    @NotBlank
    private String templateCode;
    @NotBlank
    private String name;
    @NotBlank
    private String body;
    @NotNull
    private SmsLanguage language;
    @NotNull
    private MessageType messageType;
    private String dltTemplateId;
    private boolean unicode;
}
