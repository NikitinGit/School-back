package org.example.schoolback.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.schoolback.repository.PushDeliveryRepository;
import org.example.schoolback.repository.PushDeliveryRepository.Delivery;
import org.example.schoolback.repository.PushDeviceRepository;
import org.springframework.http.HttpStatusCode;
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
    private final WebPushClient webPushClient;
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
        Optional<Delivery> next = deliveries.lockNext(clock.instant(), webPushClient.isEnabled());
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
            if ("web".equals(delivery.getPlatform())) {
                sendWeb(delivery);
            } else {
                ExpoPushClient.Result result = sending ? expo.send(delivery) : expo.receipt(delivery.getTicketId());
                handleResult(delivery, result);
            }
        } catch (RestClientResponseException ex) {
            handleHttpError(delivery, ex.getStatusCode());
        } catch (RestClientException ex) {
            retry(delivery, delivery.getTicketId());
        }
        return true;
    }

    private void sendWeb(Delivery delivery) {
        HttpStatusCode status = webPushClient.send(delivery);
        if (status.is2xxSuccessful()) {
            deliveries.finish(delivery.getId());
        } else if (status.value() == 404 || status.value() == 410) {
            devices.deleteById(delivery.getDeviceId());
        } else {
            handleHttpError(delivery, status);
        }
    }

    private void handleHttpError(Delivery delivery, HttpStatusCode status) {
        if (status.value() == 429 || status.value() == 408 || status.is5xxServerError()) {
            retry(delivery, delivery.getTicketId());
        } else {
            fail(delivery, "HTTP " + status.value());
        }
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
            String error = result.details() == null ? null : result.details().error();
            if ("DeviceNotRegistered".equals(error)) {
                devices.deleteById(delivery.getDeviceId());
            } else if ("MessageRateExceeded".equals(error)) {
                retry(delivery, null);
            } else {
                fail(delivery, error == null ? "причина неизвестна" : error);
            }
        }
    }

    private void retry(Delivery delivery, String ticketId) {
        int failures = delivery.getFailures() + 1;
        if (failures > MAX_RETRIES) {
            fail(delivery, "исчерпаны попытки доставки");
            return;
        }
        long delayMinutes = Math.min(60, 1L << (failures - 1));
        Instant next = clock.instant().plus(Duration.ofMinutes(delayMinutes));
        deliveries.schedule(delivery.getId(), ticketId == null ? quietHours.deliveryTime(next) : next, ticketId, failures);
    }

    private void fail(Delivery delivery, String reason) {
        log.warn("Не удалось выполнить доставку {} для уведомления {} ({})", delivery.getId(), delivery.getNotificationId(), reason);
        deliveries.finish(delivery.getId());
    }
}
