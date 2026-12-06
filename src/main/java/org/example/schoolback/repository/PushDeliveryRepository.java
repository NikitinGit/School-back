package org.example.schoolback.repository;

import org.example.schoolback.entity.PushDelivery;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;

public interface PushDeliveryRepository extends JpaRepository<PushDelivery, Long> {
    interface Delivery {
        long getId();
        long getDeviceId();
        String getToken();
        String getPlatform();
        String getEndpoint();
        String getP256dh();
        String getAuthSecret();
        long getNotificationId();
        long getTaskId();
        long getAnswerId();
        String getType();
        String getTitle();
        String getBody();
        String getTicketId();
        int getFailures();
    }

    /** До конца транзакции защищаем доставку от второго обработчика и устройство от смены владельца. */
    @Query(value = """
            SELECT q.id, d.id AS "deviceId", d.expo_token AS token, n.id AS "notificationId",
                   n.task_id AS "taskId", n.answer_id AS "answerId", n.event_type AS type,
                   n.title, n.body, q.ticket_id AS "ticketId", q.failures,
                   d.platform, d.endpoint, d.p256dh, d.auth_secret AS "authSecret"
            FROM push_deliveries q
            JOIN push_devices d ON d.id = q.device_id
            JOIN notifications n ON n.id = q.notification_id AND n.user_id = d.user_id
            WHERE q.next_attempt_at <= :now AND (d.platform <> 'web' OR :webEnabled)
            ORDER BY q.next_attempt_at, q.id LIMIT 1 FOR UPDATE OF d, q SKIP LOCKED
            """, nativeQuery = true)
    Optional<Delivery> lockNext(@Param("now") Instant now, @Param("webEnabled") boolean webEnabled);

    @Modifying
    @Query("""
            UPDATE PushDelivery d SET d.nextAttemptAt = :nextAttemptAt, d.ticketId = :ticketId, d.failures = :failures
            WHERE d.id = :id
            """)
    void schedule(@Param("id") long id, @Param("nextAttemptAt") Instant nextAttemptAt,
                  @Param("ticketId") String ticketId, @Param("failures") int failures);

    @Modifying
    @Query("DELETE FROM PushDelivery d WHERE d.id = :id")
    void finish(@Param("id") long id);

    @Modifying
    @Query("""
            DELETE FROM PushDelivery d WHERE d.device.id = :deviceId AND EXISTS (
                SELECT n.id FROM Notification n WHERE n.id = d.notification.id AND n.user.id <> :userId
            )
            """)
    void removeForPreviousOwner(@Param("deviceId") long deviceId, @Param("userId") long userId);
}
