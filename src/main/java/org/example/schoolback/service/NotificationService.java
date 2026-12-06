package org.example.schoolback.service;

import lombok.RequiredArgsConstructor;
import org.example.schoolback.dto.request.WebPushSubscriptionRequest;
import org.example.schoolback.dto.response.NotificationResponse;
import org.example.schoolback.entity.Notification;
import org.example.schoolback.entity.PushDelivery;
import org.example.schoolback.entity.TaskAnswer;
import org.example.schoolback.repository.NotificationRepository;
import org.example.schoolback.repository.PushDeliveryRepository;
import org.example.schoolback.repository.PushDeviceRepository;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

@Service
@Transactional
@RequiredArgsConstructor
public class NotificationService {
    private final NotificationRepository notifications;
    private final PushDeviceRepository devices;
    private final PushDeliveryRepository deliveries;
    private final UserService userService;
    private final PushQuietHours quietHours;
    private final Clock clock;

    public void answerAccepted(TaskAnswer answer) {
        Instant now = clock.instant();
        Notification notification = notifications.save(Notification.forAcceptedAnswer(answer, now));
        Instant sendAt = quietHours.deliveryTime(now);
        List<PushDelivery> pending = devices.findByUserIdOrderByIdAsc(answer.getStudent().getId()).stream()
                .map(device -> new PushDelivery(notification, device, sendAt))
                .toList();
        deliveries.saveAll(pending);
    }

    public long registerDevice(String token, String platform) {
        long userId = currentUserId();
        long deviceId = devices.register(userId, token, platform);
        deliveries.removeForPreviousOwner(deviceId, userId);
        return deviceId;
    }

    public void removeDevice(long deviceId) {
        devices.removeForUser(deviceId, currentUserId(), List.of("android", "ios"));
    }

    public long registerWebSubscription(WebPushSubscriptionRequest subscription) {
        subscription.validate();
        long userId = currentUserId();
        long deviceId = devices.registerWeb(userId, subscription.endpoint(),
                subscription.keys().p256dh(), subscription.keys().auth());
        deliveries.removeForPreviousOwner(deviceId, userId);
        return deviceId;
    }

    public void removeWebSubscription(long deviceId) {
        devices.removeForUser(deviceId, currentUserId(), List.of("web"));
    }

    @Transactional(readOnly = true)
    public List<NotificationResponse> inbox(long beforeId, int limit) {
        return notifications.findByUserIdAndIdLessThanOrderByIdDesc(currentUserId(), beforeId, Limit.of(limit));
    }

    public boolean markRead(long id) {
        return notifications.markRead(currentUserId(), id) == 1;
    }

    private long currentUserId() {
        return userService.getCurrentUser().orElseThrow().getId();
    }
}
