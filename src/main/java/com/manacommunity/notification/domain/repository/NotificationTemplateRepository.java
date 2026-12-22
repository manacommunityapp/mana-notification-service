package com.manacommunity.notification.domain.repository;

import com.manacommunity.notification.domain.entity.NotificationTemplate;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface NotificationTemplateRepository extends JpaRepository<NotificationTemplate, Long> {

    Optional<NotificationTemplate> findByCommunityIdAndCode(Long communityId, String code);

    List<NotificationTemplate> findByCommunityIdOrderByCodeAsc(Long communityId);

    boolean existsByCommunityIdAndCode(Long communityId, String code);
}
