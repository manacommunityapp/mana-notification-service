package com.manacommunity.notification.domain.repository;

import com.manacommunity.notification.domain.entity.NotificationDeadLetter;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface NotificationDeadLetterRepository extends JpaRepository<NotificationDeadLetter, Long> {

    Page<NotificationDeadLetter> findByCommunityId(Long communityId, Pageable pageable);

    Page<NotificationDeadLetter> findByCommunityIdAndResolved(Long communityId, Boolean resolved, Pageable pageable);

    List<NotificationDeadLetter> findByEventId(String eventId);

    long countByCommunityIdAndResolved(Long communityId, Boolean resolved);
}
