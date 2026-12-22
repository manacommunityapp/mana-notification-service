package com.manacommunity.notification.dto;

import com.manacommunity.notification.domain.enums.OtpPurpose;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SmsOtpVerifyRequest {
    @NotBlank
    private String phoneNumber;
    @NotBlank
    private String otp;
    @NotNull
    private OtpPurpose purpose;
}
