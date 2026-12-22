package com.manacommunity.notification;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.manacommunity.common.exception.UnauthorizedActionException;
import com.manacommunity.notification.config.JwtProperties;
import com.manacommunity.notification.controller.DeadLetterQueueController;
import com.manacommunity.notification.controller.DeliveryWebhookController;
import com.manacommunity.notification.controller.DomainEventIngestionController;
import com.manacommunity.notification.controller.EmailTemplateController;
import com.manacommunity.notification.domain.entity.NotificationDeadLetter;
import com.manacommunity.notification.domain.entity.NotificationTemplate;
import com.manacommunity.notification.domain.repository.NotificationDeadLetterRepository;
import com.manacommunity.notification.domain.repository.NotificationDeliveryLogRepository;
import com.manacommunity.notification.domain.repository.NotificationTemplateRepository;
import com.manacommunity.notification.dto.DomainEventIngestRequest;
import com.manacommunity.notification.security.JwtAuthenticationFilter;
import com.manacommunity.notification.security.JwtTokenValidator;
import com.manacommunity.notification.security.NotificationPrincipal;
import com.manacommunity.notification.service.NotificationOrchestratorService;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NotificationSecurityAndTenantIsolationTest {

    @Mock
    private NotificationDeadLetterRepository dlqRepository;
    @Mock
    private NotificationOrchestratorService orchestratorService;
    @Mock
    private NotificationTemplateRepository templateRepository;
    @Mock
    private NotificationDeliveryLogRepository deliveryLogRepository;

    @AfterEach
    void cleanup() {
        SecurityContextHolder.clearContext();
    }

    private NotificationPrincipal principal(Long userId, Long communityId, String role) {
        return new NotificationPrincipal(userId, communityId, "user@mana.test", List.of(role));
    }

    private Authentication auth(NotificationPrincipal principal, String role) {
        return new UsernamePasswordAuthenticationToken(
                principal, null, List.of(new SimpleGrantedAuthority("ROLE_" + role)));
    }

    @Test
    void jwtFilterSupportsUidAndRolesWithoutDoublePrefixAndInternalServiceKey() throws Exception {
        String secret = "test-notification-secret-key-32-chars-minimum";
        JwtProperties props = new JwtProperties(secret, "mana-community");
        JwtTokenValidator validator = new JwtTokenValidator(props);
        JwtAuthenticationFilter filter = new JwtAuthenticationFilter(validator);
        ReflectionTestUtils.setField(filter, "internalServiceKey", "super-secret-internal-key");

        String jwt = Jwts.builder()
                .issuer("mana-community")
                .subject("admin@mana.test")
                .claim("uid", 42L)
                .claim("communityId", 7L)
                .claim("role", "ROLE_ADMIN")
                .signWith(Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8)))
                .compact();

        MockHttpServletRequest req = new MockHttpServletRequest("GET", "/api/notifications");
        req.addHeader("Authorization", "Bearer " + jwt);
        filter.doFilter(req, new MockHttpServletResponse(), new MockFilterChain());

        Authentication parsed = SecurityContextHolder.getContext().getAuthentication();
        assertNotNull(parsed);
        NotificationPrincipal np = assertInstanceOf(NotificationPrincipal.class, parsed.getPrincipal());
        assertEquals(42L, np.getUserId());
        assertEquals(7L, np.getCommunityId());
        assertTrue(parsed.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority())));

        SecurityContextHolder.clearContext();

        MockHttpServletRequest internalReq = new MockHttpServletRequest("POST", "/api/notifications/events");
        internalReq.addHeader("X-Internal-Service-Key", "super-secret-internal-key");
        filter.doFilter(internalReq, new MockHttpServletResponse(), new MockFilterChain());
        Authentication internalAuth = SecurityContextHolder.getContext().getAuthentication();
        assertNotNull(internalAuth);
        assertTrue(internalAuth.getAuthorities().stream()
                .anyMatch(a -> "ROLE_INTERNAL_SERVICE".equals(a.getAuthority())));
    }

    @Test
    void dlqTemplateAndEventIngestionRejectCrossCommunityAccess() {
        NotificationPrincipal comm1Admin = principal(10L, 1L, "ADMIN");
        Authentication auth1 = auth(comm1Admin, "ADMIN");

        DeadLetterQueueController dlqController =
                new DeadLetterQueueController(dlqRepository, orchestratorService, new ObjectMapper());
        assertThrows(UnauthorizedActionException.class,
                () -> dlqController.getDlqRecords(2L, null, PageRequest.of(0, 10), comm1Admin, auth1));

        NotificationDeadLetter dlqInComm2 = NotificationDeadLetter.builder().id(5L).communityId(2L).build();
        when(dlqRepository.findById(5L)).thenReturn(Optional.of(dlqInComm2));
        assertThrows(UnauthorizedActionException.class,
                () -> dlqController.resolveDlqEntry(5L, "notes", comm1Admin, auth1));

        EmailTemplateController templateController = new EmailTemplateController(templateRepository);
        NotificationTemplate tplComm2 = NotificationTemplate.builder().id(9L).communityId(2L).build();
        when(templateRepository.findById(9L)).thenReturn(Optional.of(tplComm2));
        assertThrows(UnauthorizedActionException.class,
                () -> templateController.delete(9L, comm1Admin, auth1));

        DomainEventIngestionController eventController = new DomainEventIngestionController(orchestratorService);
        DomainEventIngestRequest crossTenantEvent = DomainEventIngestRequest.builder()
                .eventType("ORDER_PLACED")
                .eventId("evt-1")
                .communityId(2L)
                .build();
        assertThrows(UnauthorizedActionException.class,
                () -> eventController.ingestEvent(crossTenantEvent, comm1Admin, auth1));
    }

    @Test
    void deliveryWebhookRejectsInvalidSecretWhenConfigured() {
        DeliveryWebhookController controller = new DeliveryWebhookController(deliveryLogRepository);
        ReflectionTestUtils.setField(controller, "configuredWebhookSecret", "webhook-hmac-secret");

        var forbidden = controller.updateStatus(
                "wrong-secret",
                null,
                new DeliveryWebhookController.WebhookStatusUpdate("msg-1", "DELIVERED", null));
        assertEquals(403, forbidden.getStatusCode().value());

        when(deliveryLogRepository.findByProviderMessageId("msg-1")).thenReturn(Optional.empty());
        var allowed = controller.updateStatus(
                "webhook-hmac-secret",
                null,
                new DeliveryWebhookController.WebhookStatusUpdate("msg-1", "DELIVERED", null));
        assertEquals(200, allowed.getStatusCode().value());
    }
}
