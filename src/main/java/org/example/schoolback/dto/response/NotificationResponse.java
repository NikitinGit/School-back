package org.example.schoolback.dto.response;

import java.time.Instant;

public record NotificationResponse(long id, String type, String title, String body,
                                   long taskId, long answerId, Instant createdAt, boolean read) {}
