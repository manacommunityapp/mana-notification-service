package com.manacommunity.notification.service;

import com.manacommunity.notification.config.SmsProperties;
import com.manacommunity.notification.domain.entity.SmsOtpTransaction;
import com.manacommunity.notification.domain.enums.OtpPurpose;
import com.manacommunity.notification.domain.enums.OtpStatus;
import com.manacommunity.notification.domain.repository.SmsOtpTransactionRepository;
import com.manacommunity.notification.dto.SendSmsRequest;
import com.manacommunity.notification.dto.SmsOtpRequest;
import com.manacommunity.notification.dto.SmsOtpResponse;
import com.manacommunity.notification.dto.SmsOtpVerifyRequest;
import com.manacommunity.notification.exception.SmsOtpExpiredException;
import com.manacommunity.notification.exception.SmsOtpVerificationException;
import com.manacommunity.notification.exception.SmsRateLimitException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SmsOtpWorkflowTest {

    @Mock
    private SmsOtpTransactionRepository otpRepo;

    @Mock
    private SmsService smsService;

    @Mock
    private PhoneNumberService phoneNumberService;

    @Mock
    private SmsRateLimiter rateLimiter;

    @Mock
    private PasswordEncoder passwordEncoder;

    private SmsProperties smsProperties;
    private SmsOtpService otpService;

    @BeforeEach
    void setUp() {
        smsProperties = new SmsProperties();
        smsProperties.setEnabled(true);
        SmsProperties.Otp otpConfig = new SmsProperties.Otp();
        otpConfig.setLength(6);
        otpConfig.setExpiryMinutes(10);
        otpConfig.setMaxAttempts(3);
        otpConfig.setMaxSendsPerHour(5);
        smsProperties.setOtp(otpConfig);

        otpService = new SmsOtpService(
                otpRepo,
                smsService,
                phoneNumberService,
                rateLimiter,
                smsProperties,
                passwordEncoder
        );

        lenient().when(phoneNumberService.normalize(any())).thenAnswer(inv -> inv.getArgument(0));
        lenient().when(phoneNumberService.mask(any())).thenReturn("+91 ******1234");
    }

    @Test
    void testSendOtpSuccess() {
        SmsOtpRequest req = SmsOtpRequest.builder()
                .phoneNumber("+919876541234")
                .purpose(OtpPurpose.LOGIN)
                .build();

        when(otpRepo.countRecentSends(eq("+919876541234"), eq(OtpPurpose.LOGIN), any()))
                .thenReturn(0L);
        when(passwordEncoder.encode(any())).thenReturn("hashed_otp_token");
        when(smsService.send(any(SendSmsRequest.class))).thenReturn(101L);

        SmsOtpResponse response = otpService.sendOtp(req, "127.0.0.1");

        assertTrue(response.isSuccess());
        assertEquals("+91 ******1234", response.getMaskedPhone());
        assertEquals("OTP sent successfully", response.getMessage());

        ArgumentCaptor<SmsOtpTransaction> txCaptor = ArgumentCaptor.forClass(SmsOtpTransaction.class);
        verify(otpRepo, atLeastOnce()).save(txCaptor.capture());

        SmsOtpTransaction savedTx = txCaptor.getValue();
        assertEquals("+919876541234", savedTx.getPhoneNumber());
        assertEquals("hashed_otp_token", savedTx.getOtpHash());
        assertEquals(OtpPurpose.LOGIN, savedTx.getPurpose());
        assertEquals(OtpStatus.CREATED, savedTx.getStatus());
        assertEquals(3, savedTx.getMaxAttempts());
    }

    @Test
    void testSendOtpRateLimitExceeded() {
        SmsOtpRequest req = SmsOtpRequest.builder()
                .phoneNumber("+919876541234")
                .purpose(OtpPurpose.LOGIN)
                .build();

        when(otpRepo.countRecentSends(eq("+919876541234"), eq(OtpPurpose.LOGIN), any()))
                .thenReturn(5L);

        assertThrows(SmsRateLimitException.class, () -> otpService.sendOtp(req, "127.0.0.1"));
        verify(smsService, never()).send(any());
    }

    @Test
    void testVerifyOtpSuccess() {
        SmsOtpVerifyRequest req = SmsOtpVerifyRequest.builder()
                .phoneNumber("+919876541234")
                .otp("123456")
                .purpose(OtpPurpose.LOGIN)
                .build();

        SmsOtpTransaction tx = SmsOtpTransaction.builder()
                .phoneNumber("+919876541234")
                .otpHash("hashed_otp_token")
                .purpose(OtpPurpose.LOGIN)
                .status(OtpStatus.CREATED)
                .expiresAt(LocalDateTime.now().plusMinutes(5))
                .attemptCount(0)
                .maxAttempts(3)
                .build();

        when(otpRepo.findFirstByPhoneNumberAndPurposeAndStatusOrderByCreatedAtDesc(
                eq("+919876541234"), eq(OtpPurpose.LOGIN), eq(OtpStatus.CREATED)))
                .thenReturn(Optional.of(tx));
        when(passwordEncoder.matches("123456", "hashed_otp_token")).thenReturn(true);

        SmsOtpResponse response = otpService.verifyOtp(req);

        assertTrue(response.isSuccess());
        assertEquals("OTP verified successfully", response.getMessage());
        assertEquals(OtpStatus.VERIFIED, tx.getStatus());
        assertNotNull(tx.getVerifiedAt());
        verify(otpRepo, times(1)).save(tx);
    }

    @Test
    void testVerifyOtpExpired() {
        SmsOtpVerifyRequest req = SmsOtpVerifyRequest.builder()
                .phoneNumber("+919876541234")
                .otp("123456")
                .purpose(OtpPurpose.LOGIN)
                .build();

        SmsOtpTransaction tx = SmsOtpTransaction.builder()
                .phoneNumber("+919876541234")
                .otpHash("hashed_otp_token")
                .purpose(OtpPurpose.LOGIN)
                .status(OtpStatus.CREATED)
                .expiresAt(LocalDateTime.now().minusMinutes(1))
                .attemptCount(0)
                .maxAttempts(3)
                .build();

        when(otpRepo.findFirstByPhoneNumberAndPurposeAndStatusOrderByCreatedAtDesc(
                eq("+919876541234"), eq(OtpPurpose.LOGIN), eq(OtpStatus.CREATED)))
                .thenReturn(Optional.of(tx));

        assertThrows(SmsOtpExpiredException.class, () -> otpService.verifyOtp(req));
        assertEquals(OtpStatus.EXPIRED, tx.getStatus());
        verify(otpRepo, times(1)).save(tx);
    }

    @Test
    void testVerifyOtpInvalidCode() {
        SmsOtpVerifyRequest req = SmsOtpVerifyRequest.builder()
                .phoneNumber("+919876541234")
                .otp("999999")
                .purpose(OtpPurpose.LOGIN)
                .build();

        SmsOtpTransaction tx = SmsOtpTransaction.builder()
                .phoneNumber("+919876541234")
                .otpHash("hashed_otp_token")
                .purpose(OtpPurpose.LOGIN)
                .status(OtpStatus.CREATED)
                .expiresAt(LocalDateTime.now().plusMinutes(5))
                .attemptCount(1)
                .maxAttempts(3)
                .build();

        when(otpRepo.findFirstByPhoneNumberAndPurposeAndStatusOrderByCreatedAtDesc(
                eq("+919876541234"), eq(OtpPurpose.LOGIN), eq(OtpStatus.CREATED)))
                .thenReturn(Optional.of(tx));
        when(passwordEncoder.matches("999999", "hashed_otp_token")).thenReturn(false);

        SmsOtpVerificationException ex = assertThrows(
                SmsOtpVerificationException.class, () -> otpService.verifyOtp(req));
        assertTrue(ex.getMessage().contains("Invalid OTP"));
        assertEquals(2, tx.getAttemptCount());
        verify(otpRepo, times(1)).save(tx);
    }

    @Test
    void testVerifyOtpMaxAttemptsBlocked() {
        SmsOtpVerifyRequest req = SmsOtpVerifyRequest.builder()
                .phoneNumber("+919876541234")
                .otp("999999")
                .purpose(OtpPurpose.LOGIN)
                .build();

        SmsOtpTransaction tx = SmsOtpTransaction.builder()
                .phoneNumber("+919876541234")
                .otpHash("hashed_otp_token")
                .purpose(OtpPurpose.LOGIN)
                .status(OtpStatus.CREATED)
                .expiresAt(LocalDateTime.now().plusMinutes(5))
                .attemptCount(3)
                .maxAttempts(3)
                .build();

        when(otpRepo.findFirstByPhoneNumberAndPurposeAndStatusOrderByCreatedAtDesc(
                eq("+919876541234"), eq(OtpPurpose.LOGIN), eq(OtpStatus.CREATED)))
                .thenReturn(Optional.of(tx));

        SmsOtpVerificationException ex = assertThrows(
                SmsOtpVerificationException.class, () -> otpService.verifyOtp(req));
        assertTrue(ex.getMessage().contains("Max verification attempts exceeded"));
        assertEquals(OtpStatus.BLOCKED, tx.getStatus());
        assertEquals(4, tx.getAttemptCount());
        verify(otpRepo, times(1)).save(tx);
    }
}
