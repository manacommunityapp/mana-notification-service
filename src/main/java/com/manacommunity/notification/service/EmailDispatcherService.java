package com.manacommunity.notification.service;

import com.manacommunity.notification.config.NotificationProperties;
import com.manacommunity.notification.domain.entity.NotificationDeliveryLog;
import com.manacommunity.notification.domain.entity.NotificationDeliveryLog.DeliveryChannel;
import com.manacommunity.notification.domain.entity.NotificationDeliveryLog.DeliveryStatus;
import com.manacommunity.notification.domain.entity.NotificationTemplate;
import com.manacommunity.notification.domain.repository.NotificationDeliveryLogRepository;
import com.manacommunity.notification.domain.repository.NotificationTemplateRepository;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.thymeleaf.context.Context;
import org.thymeleaf.spring6.SpringTemplateEngine;

import java.nio.charset.StandardCharsets;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class EmailDispatcherService {

    private final JavaMailSender mailSender;
    private final SpringTemplateEngine templateEngine;
    private final NotificationTemplateRepository templateRepo;
    private final NotificationDeliveryLogRepository logRepo;
    private final NotificationProperties props;

    @Async
    public void sendEmail(Long communityId, Long userId, String to, String templateCode,
                          String subjectOverride, Map<String, Object> variables) {
        if (!props.mail().enabled()) {
            log.info("Email dispatch disabled — skipping send to {} [template: {}]", to, templateCode);
            saveLog(communityId, userId, to, templateCode, subjectOverride, DeliveryStatus.SKIPPED_DISABLED, "MAIL_DISABLED");
            return;
        }

        String recipient = resolveRecipient(to);
        String htmlBody;
        String subject = subjectOverride;

        try {
            // Check if DB custom template exists first
            var customTpl = templateRepo.findByCommunityIdAndCode(communityId, templateCode);
            if (customTpl.isPresent()) {
                htmlBody = renderCustomTemplate(customTpl.get(), variables);
                if (subject == null) subject = customTpl.get().getSubjectTemplate();
            } else {
                // Fall back to classpath Thymeleaf HTML file (e.g. "email/tournament-announcement")
                Context context = new Context();
                if (variables != null) context.setVariables(variables);
                htmlBody = templateEngine.process("email/" + templateCode.toLowerCase().replace("_", "-"), context);
            }

            if (subject == null) subject = "Notification from Mana Community";

            MimeMessage mimeMessage = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(
                    mimeMessage, MimeMessageHelper.MULTIPART_MODE_MIXED_RELATED, StandardCharsets.UTF_8.name());

            helper.setFrom(props.mail().from(), props.mail().fromName());
            helper.setTo(recipient);
            helper.setSubject(subject);
            helper.setText(htmlBody, true);

            mailSender.send(mimeMessage);
            log.info("Submitted email to {} via template {}", recipient, templateCode);
            saveLog(communityId, userId, recipient, templateCode, subject, DeliveryStatus.SENT, null);

        } catch (Exception ex) {
            log.error("Failed to send email to {}: {}", recipient, ex.getMessage(), ex);
            saveLog(communityId, userId, recipient, templateCode, subject, DeliveryStatus.FAILED, ex.getMessage());
        }
    }

    private String renderCustomTemplate(NotificationTemplate tpl, Map<String, Object> variables) {
        String html = tpl.getHtmlContent();
        if (variables != null) {
            for (Map.Entry<String, Object> entry : variables.entrySet()) {
                html = html.replace("{{" + entry.getKey() + "}}", String.valueOf(entry.getValue()));
            }
        }
        return html;
    }

    private String resolveRecipient(String originalTo) {
        String mode = props.mail().recipientMode();
        if ("REDIRECT".equalsIgnoreCase(mode)) {
            return props.mail().defaultRecipient();
        }
        return originalTo;
    }

    private void saveLog(Long communityId, Long userId, String recipient, String tplCode,
                         String subject, DeliveryStatus status, String error) {
        try {
            logRepo.save(NotificationDeliveryLog.builder()
                    .communityId(communityId)
                    .userId(userId)
                    .recipient(recipient)
                    .channel(DeliveryChannel.EMAIL)
                    .templateCode(tplCode)
                    .subject(subject)
                    .status(status)
                    .errorMessage(error)
                    .build());
        } catch (Exception e) {
            log.warn("Failed to persist delivery log: {}", e.getMessage());
        }
    }
}
