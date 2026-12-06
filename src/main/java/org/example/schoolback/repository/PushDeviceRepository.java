package org.example.schoolback.repository;

import jakarta.persistence.LockModeType;
import org.example.schoolback.entity.PushDevice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface PushDeviceRepository extends JpaRepository<PushDevice, Long> {
    /** Удерживаем устройства за текущим владельцем, пока формируется очередь доставок. */
    @Lock(LockModeType.PESSIMISTIC_READ)
    List<PushDevice> findByUserIdOrderByIdAsc(long userId);

    @Query(value = """
            INSERT INTO push_devices (user_id, expo_token, platform) VALUES (:userId, :token, :platform)
            ON CONFLICT (expo_token) DO UPDATE SET user_id = EXCLUDED.user_id, platform = EXCLUDED.platform
            RETURNING id
            """, nativeQuery = true)
    long register(@Param("userId") long userId, @Param("token") String token, @Param("platform") String platform);

    @Modifying
    @Query("DELETE FROM PushDevice d WHERE d.id = :deviceId AND d.user.id = :userId")
    void removeForUser(@Param("deviceId") long deviceId, @Param("userId") long userId);
}
