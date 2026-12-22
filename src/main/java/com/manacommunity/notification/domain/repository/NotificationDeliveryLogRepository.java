package com.manacommunity.notification.domain.repository;

import com.manacommunity.notification.domain.entity.NotificationDeliveryLog;
import com.manacommunity.notification.domain.entity.NotificationDeliveryLog.DeliveryChannel;
import com.manacommunity.notification.domain.entity.NotificationDeliveryLog.DeliveryStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.Instant;

@Repository
public interface NotificationDeliveryLogRepository extends JpaRepository<NotificationDeliveryLog, Long> {

    Page<NotificationDeliveryLog> findByCommunityIdOrderByCreatedAtDesc(Long communityId, Pageable pageable);

    Page<NotificationDeliveryLog> findByCommunityIdAndChannelOrderByCreatedAtDesc(
            Long communityId, DeliveryChannel channel, Pageable pageable);

    Page<NotificationDeliveryLog> findByCommunityIdAndStatusOrderByCreatedAtDesc(
            Long communityId, DeliveryStatus status, Pageable pageable);

    java.util.Optional<NotificationDeliveryLog> findByProviderMessageId(String providerMessageId);

    int deleteByCreatedAtBefore(Instant cutoff);
}
