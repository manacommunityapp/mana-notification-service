package com.manacommunity.notification.domain.repository;

import com.manacommunity.notification.domain.entity.UserNotificationPreference;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserNotificationPreferenceRepository extends JpaRepository<UserNotificationPreference, Long> {

    Optional<UserNotificationPreference> findByCommunityIdAndUserId(Long communityId, Long userId);
}
