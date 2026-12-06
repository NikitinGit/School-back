package org.example.schoolback.service;

import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Optional;

/** Расписание доставки push по УВД-1. Для публикации в центре уведомлений задержка не применяется. */
@Service
public class PushQuietHours {
    private static final ZoneId SCHOOL_ZONE = ZoneId.of("Asia/Yekaterinburg");
    private static final LocalTime QUIET_START = LocalTime.of(22, 0);
    private static final LocalTime QUIET_END = LocalTime.of(8, 0);
    private static final Duration MIN_LESSON_NOTICE = Duration.ofMinutes(15);

    public Instant deliveryTime(Instant scheduledAt) {
        ZonedDateTime schoolTime = scheduledAt.atZone(SCHOOL_ZONE);
        LocalDate date = schoolTime.toLocalDate();
        LocalTime time = schoolTime.toLocalTime();
        if (!time.isBefore(QUIET_START)) {
            date = date.plusDays(1);
        } else if (!time.isBefore(QUIET_END)) {
            return scheduledAt;
        }
        return date.atTime(QUIET_END).atZone(SCHOOL_ZONE).toInstant();
    }

    /** По ИНТ-55 переносим напоминание на утро, только если до занятия останется больше 15 минут. */
    public Optional<Instant> lessonReminderDeliveryTime(Instant scheduledAt, Instant lessonStartsAt) {
        Instant deliveryAt = deliveryTime(scheduledAt);
        if (!deliveryAt.equals(scheduledAt) && !lessonStartsAt.isAfter(deliveryAt.plus(MIN_LESSON_NOTICE))) {
            return Optional.empty();
        }
        return Optional.of(deliveryAt);
    }
}
