package org.example.schoolback.repository;

import org.example.schoolback.dto.response.NotificationResponse;
import org.example.schoolback.entity.Notification;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Long> {
    List<NotificationResponse> findByUserIdAndIdLessThanOrderByIdDesc(long userId, long beforeId, Limit limit);

    @Modifying
    @Query("UPDATE Notification n SET n.read = true WHERE n.id = :id AND n.user.id = :userId")
    int markRead(@Param("userId") long userId, @Param("id") long id);
}
