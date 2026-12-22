package com.manacommunity.notification.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.manacommunity.notification.domain.entity.NotificationDeadLetter;
import com.manacommunity.notification.domain.repository.NotificationDeadLetterRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DeliveryRetryHandlerTest {

    @Mock
    private NotificationDeadLetterRepository dlqRepo;

    private DeliveryRetryHandler retryHandler;

    @BeforeEach
    void setUp() {
        retryHandler = new DeliveryRetryHandler(dlqRepo, new ObjectMapper());
    }

    @Test
    void testSuccessfulActionDoesNotTriggerDlq() throws Exception {
        String result = retryHandler.executeWithRetry(
                "EMAIL",
                "evt-200",
                1L,
                10L,
                "user@example.com",
                "Hello",
                () -> "OK"
        );

        assertEquals("OK", result);
        verify(dlqRepo, never()).save(any());
    }

    @Test
    void testExhaustedRetriesSavesToDeadLetterQueue() {
        assertThrows(IOException.class, () -> {
            retryHandler.executeWithRetry(
                    "EMAIL",
                    "evt-201",
                    1L,
                    10L,
                    "user@example.com",
                    "Message payload",
                    () -> {
                        throw new IOException("Simulated network timeout");
                    }
            );
        });

        ArgumentCaptor<NotificationDeadLetter> captor = ArgumentCaptor.forClass(NotificationDeadLetter.class);
        verify(dlqRepo, times(1)).save(captor.capture());

        NotificationDeadLetter saved = captor.getValue();
        assertEquals("evt-201", saved.getEventId());
        assertEquals("EMAIL", saved.getChannel());
        assertEquals("user@example.com", saved.getRecipient());
        assertEquals(3, saved.getRetryCount());
        assertFalse(saved.getResolved());
        assertTrue(saved.getFailureReason().contains("Simulated network timeout"));
    }
}
