package com.manacommunity.notification.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.Map;

public record SendEmailRequest(
        @NotNull Long communityId,
        @NotBlank @Email String to,
        @NotBlank String templateCode,
        String subjectOverride,
        Map<String, Object> variables
) {}
