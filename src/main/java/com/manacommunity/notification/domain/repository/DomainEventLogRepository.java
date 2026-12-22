package com.manacommunity.notification.domain.repository;

import com.manacommunity.notification.domain.entity.DomainEventLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface DomainEventLogRepository extends JpaRepository<DomainEventLog, Long> {
    Optional<DomainEventLog> findByEventIdAndEventType(String eventId, String eventType);
}
