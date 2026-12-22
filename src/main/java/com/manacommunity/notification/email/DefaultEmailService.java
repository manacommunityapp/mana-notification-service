package com.manacommunity.notification.email;

import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class DefaultEmailService implements EmailService {

    private final JavaMailSender mailSender;

    @Override
    public void send(EmailMessage message) {
        if (message == null || message.to() == null) {
            return;
        }
        try {
            MimeMessage mime = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mime, false, StandardCharsets.UTF_8.name());
            helper.setTo(message.to());
            if (message.from() != null && !message.from().isBlank()) {
                helper.setFrom(message.from(), message.fromName());
            }
            helper.setSubject(message.subject() != null ? message.subject() : "Notification");
            helper.setText(message.htmlBody() != null ? message.htmlBody() : "", true);
            mailSender.send(mime);
            log.info("[DefaultEmailService] Sent email to: {}", message.to());
        } catch (Exception ex) {
            log.warn("[DefaultEmailService] Failed to send email to {}: {}", message.to(), ex.getMessage());
        }
    }

    @Override
    public void sendAll(List<EmailMessage> messages) {
        if (messages != null) {
            messages.forEach(this::send);
        }
    }
}
