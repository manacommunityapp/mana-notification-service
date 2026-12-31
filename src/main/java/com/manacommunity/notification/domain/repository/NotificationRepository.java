package com.manacommunity.notification.domain.repository;

import com.manacommunity.notification.domain.entity.Notification;
import com.manacommunity.notification.domain.entity.Notification.NotificationCategory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;

@Repository
public interface NotificationRepository extends JpaRepository<Notification, Long> {

    Page<Notification> findByUserIdAndDismissedFalseOrderByCreatedAtDesc(Long userId, Pageable pageable);

    Page<Notification> findByUserIdAndCategoryAndDismissedFalseOrderByCreatedAtDesc(
            Long userId, NotificationCategory category, Pageable pageable);

    long countByUserIdAndReadFalseAndDismissedFalse(Long userId);

    @Modifying
    @Query("UPDATE InboxNotification n SET n.read = true, n.readAt = :readAt WHERE n.userId = :userId AND n.id IN :ids")
    int markAsRead(@Param("userId") Long userId, @Param("ids") List<Long> ids, @Param("readAt") Instant readAt);

    @Modifying
    @Query("UPDATE InboxNotification n SET n.read = true, n.readAt = :readAt WHERE n.userId = :userId AND n.read = false")
    int markAllAsRead(@Param("userId") Long userId, @Param("readAt") Instant readAt);

    @Modifying
    @Query("UPDATE InboxNotification n SET n.dismissed = true WHERE n.userId = :userId AND n.id = :id")
    int dismiss(@Param("userId") Long userId, @Param("id") Long id);

    @Modifying
    @Query("UPDATE InboxNotification n SET n.dismissed = true WHERE n.userId = :userId AND n.dismissed = false")
    int dismissAll(@Param("userId") Long userId);

    @Modifying
    @Query("DELETE FROM InboxNotification n WHERE n.createdAt < :before")
    int deleteExpired(@Param("before") Instant before);
}
