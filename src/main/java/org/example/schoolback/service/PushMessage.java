package org.example.schoolback.service;

import org.example.schoolback.repository.PushDeliveryRepository.Delivery;

import java.util.Map;

record PushMessage(String title, String body, Map<String, Object> data) {
    static PushMessage from(Delivery delivery) {
        return new PushMessage(delivery.getTitle(), delivery.getBody(),
                Map.of("type", delivery.getType(), "notificationId", delivery.getNotificationId(),
                        "screen", "task", "taskId", delivery.getTaskId(), "answerId", delivery.getAnswerId()));
    }
}
