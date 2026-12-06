package org.example.schoolback.service;

import org.example.schoolback.repository.PushDeliveryRepository.Delivery;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.Duration;
import java.util.List;
import java.util.Map;

@Service
public class ExpoPushClient {
    private final RestClient client;

    public ExpoPushClient(RestClient.Builder builder, @Value("${push.expo.base-url}") String baseUrl,
                          @Value("${push.expo.access-token}") String accessToken) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(3));
        factory.setReadTimeout(Duration.ofSeconds(5));
        builder.baseUrl(baseUrl).requestFactory(factory);
        if (!accessToken.isBlank()) {
            builder.defaultHeaders(headers -> headers.setBearerAuth(accessToken));
        }
        client = builder.build();
    }

    public record Details(String error) {}
    public record Result(String status, String id, Details details) {}
    private record Tickets(List<Result> data) {}
    private record Receipts(Map<String, Result> data) {}

    public Result send(Delivery delivery) {
        var message = Map.of("to", delivery.getToken(), "title", delivery.getTitle(), "body", delivery.getBody(),
                "sound", "default", "data", Map.of("type", delivery.getType(), "notificationId", delivery.getNotificationId(),
                        "screen", "task", "taskId", delivery.getTaskId(), "answerId", delivery.getAnswerId()));
        Tickets tickets = client.post().uri("/send").contentType(MediaType.APPLICATION_JSON)
                .body(List.of(message)).retrieve().body(Tickets.class);
        if (tickets == null || tickets.data() == null || tickets.data().size() != 1 || tickets.data().getFirst() == null) {
            throw new RestClientException("Expo response is missing a push ticket");
        }
        return tickets.data().getFirst();
    }

    public Result receipt(String ticketId) {
        Receipts receipts = client.post().uri("/getReceipts").contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("ids", List.of(ticketId))).retrieve().body(Receipts.class);
        if (receipts == null || receipts.data() == null || !receipts.data().containsKey(ticketId)) {
            throw new RestClientException("Expo receipt is not available");
        }
        return receipts.data().get(ticketId);
    }
}
