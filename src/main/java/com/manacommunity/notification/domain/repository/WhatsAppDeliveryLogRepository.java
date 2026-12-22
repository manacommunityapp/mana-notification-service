package com.manacommunity.notification.domain.repository;
import com.manacommunity.notification.domain.entity.WhatsAppDeliveryLog;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface WhatsAppDeliveryLogRepository extends JpaRepository<WhatsAppDeliveryLog, Long> {
    List<WhatsAppDeliveryLog> findByRecipientPhoneOrderByCreatedAtDesc(String recipientPhone);
}
