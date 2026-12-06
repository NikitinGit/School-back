package org.example.schoolback.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.schoolback.repository.PushDeliveryRepository;
import org.example.schoolback.repository.PushDeliveryRepository.Delivery;
import org.example.schoolback.repository.PushDeviceRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class PushDeliveryWorker {
    private static final Duration RECEIPT_DELAY = Duration.ofMinutes(15);
    private static final int MAX_RETRIES = 12;
    private final TransactionTemplate transactions;
    private final PushDeliveryRepository deliveries;
    private final PushDeviceRepository devices;
    private final ExpoPushClient expo;
    private final PushQuietHours quietHours;
    private final Clock clock;

    @Scheduled(fixedDelayString = "${push.poll-delay-ms}")
    public void dispatch() {
        for (int i = 0; i < 50; i++) {
            if (!Boolean.TRUE.equals(transactions.execute(tx -> processNext()))) {
                return;
            }
        }
    }

    private boolean processNext() {
        Optional<Delivery> next = deliveries.lockNext(clock.instant());
        if (next.isEmpty()) {
            return false;
        }
        Delivery delivery = next.get();
        boolean sending = delivery.getTicketId() == null;
        Instant now = clock.instant();
        if (sending) {
            Instant allowedAt = quietHours.deliveryTime(now);
            if (allowedAt.isAfter(now)) {
                deliveries.schedule(delivery.getId(), allowedAt, null, delivery.getFailures());
                return true;
            }
        }

        try {
            ExpoPushClient.Result result = sending ? expo.send(delivery) : expo.receipt(delivery.getTicketId());
            handleResult(delivery, result);
        } catch (RestClientResponseException ex) {
            if (ex.getStatusCode().value() == 429 || ex.getStatusCode().value() == 408 || ex.getStatusCode().is5xxServerError()) {
                retry(delivery, delivery.getTicketId());
            } else {
                fail(delivery, "HTTP " + ex.getStatusCode().value());
            }
        } catch (RestClientException ex) {
            retry(delivery, delivery.getTicketId());
        }
        return true;
    }

    private void handleResult(Delivery delivery, ExpoPushClient.Result result) {
        if (result == null || result.status() == null) {
            retry(delivery, delivery.getTicketId());
        } else if ("ok".equals(result.status())) {
            if (delivery.getTicketId() != null) {
                deliveries.finish(delivery.getId());
            } else if (result.id() != null && !result.id().isBlank()) {
                deliveries.schedule(delivery.getId(), clock.instant().plus(RECEIPT_DELAY), result.id(), delivery.getFailures());
            } else {
                retry(delivery, null);
            }
        } else {
            String error = result.details() == null ? "unknown" : result.details().error();
            if ("DeviceNotRegistered".equals(error)) {
                devices.deleteById(delivery.getDeviceId());
            } else if ("MessageRateExceeded".equals(error)) {
                retry(delivery, null);
            } else {
                fail(delivery, error);
            }
        }
    }

    private void retry(Delivery delivery, String ticketId) {
        int failures = delivery.getFailures() + 1;
        if (failures > MAX_RETRIES) {
            fail(delivery, "retry limit reached");
            return;
        }
        long delayMinutes = Math.min(60, 1L << (failures - 1));
        Instant next = clock.instant().plus(Duration.ofMinutes(delayMinutes));
        deliveries.schedule(delivery.getId(), ticketId == null ? quietHours.deliveryTime(next) : next, ticketId, failures);
    }

    private void fail(Delivery delivery, String reason) {
        log.warn("Push delivery {} for notification {} failed: {}", delivery.getId(), delivery.getNotificationId(), reason);
        deliveries.finish(delivery.getId());
    }
}
