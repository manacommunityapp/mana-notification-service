package com.manacommunity.notification.domain.repository;

import com.manacommunity.notification.domain.entity.NotificationTheme;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface NotificationThemeRepository extends JpaRepository<NotificationTheme, Long> {

    List<NotificationTheme> findByCommunityIdOrderByCreatedAtDesc(Long communityId);

    Optional<NotificationTheme> findByCommunityIdAndIsDefaultTrue(Long communityId);
}
