package com.manacommunity.notification.exception;

import com.manacommunity.common.exception.ManaCommunityException;

import org.springframework.http.HttpStatus;

public class SmsOtpExpiredException extends ManaCommunityException {
    public SmsOtpExpiredException() {
        super("OTP has expired", HttpStatus.GONE, "OTP_EXPIRED");
    }
}
