package com.backend.notificationservice.notification;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    List<Notification> findTop50ByUserIdAndResolvedFalseOrderByCreatedAtDesc(Long userId);

    Optional<Notification> findByIdAndUserIdAndResolvedFalse(Long id, Long userId);

    Optional<Notification> findByScanId(String scanId);

    @Modifying
    @Query("UPDATE Notification n SET n.read = true WHERE n.userId = :userId AND n.read = false AND n.resolved = false")
    int markAllAsRead(@Param("userId") Long userId);
}
