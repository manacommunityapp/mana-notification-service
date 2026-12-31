package com.manacommunity.notification;

import com.intuit.karate.junit5.Karate;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class NotificationKarateTest {

    @LocalServerPort
    private int port;

    @Karate.Test
    Karate notificationApi() {
        System.setProperty("karate.baseUrl", "http://localhost:" + port);
        System.setProperty("karate.internalKey", "dev-karate-internal-service-key-0123456789");
        return Karate.run("classpath:karate/notification.feature");
    }
}
