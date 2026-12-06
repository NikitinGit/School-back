package org.example.schoolback.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import nl.martijndwars.webpush.AbstractPushService;
import nl.martijndwars.webpush.Encoding;
import nl.martijndwars.webpush.HttpRequest;
import nl.martijndwars.webpush.Notification;
import nl.martijndwars.webpush.Utils;
import org.bouncycastle.jce.provider.BouncyCastleProvider;
import org.example.schoolback.repository.PushDeliveryRepository.Delivery;
import org.jose4j.lang.JoseException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.security.GeneralSecurityException;
import java.security.Security;
import java.time.Duration;
import java.util.Base64;

@Service
public class WebPushClient {
    private final String publicKey;
    private final Vapid vapid;
    private final ObjectMapper mapper;
    private final RestClient client;

    public WebPushClient(RestClient.Builder builder, ObjectMapper mapper,
                         @Value("${push.web.public-key}") String publicKey,
                         @Value("${push.web.private-key}") String privateKey,
                         @Value("${push.web.subject}") String subject) {
        this.publicKey = publicKey;
        this.mapper = mapper;
        HttpClient http = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NEVER)
                .connectTimeout(Duration.ofSeconds(3)).build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(http);
        factory.setReadTimeout(Duration.ofSeconds(5));
        this.client = builder.requestFactory(factory).build();
        if (publicKey.isBlank() && privateKey.isBlank() && subject.isBlank()) {
            this.vapid = null;
            return;
        }
        if (publicKey.isBlank() || privateKey.isBlank() || !validContact(subject)) {
            throw new IllegalStateException("Для Web Push необходимы пара ключей VAPID и контакт mailto: или HTTPS");
        }
        Security.addProvider(new BouncyCastleProvider());
        try {
            byte[] point = Base64.getUrlDecoder().decode(publicKey);
            if (point.length != 65 || point[0] != 4 || Base64.getUrlDecoder().decode(privateKey).length != 32) {
                throw new IllegalArgumentException("Некорректный формат ключей VAPID");
            }
            this.vapid = new Vapid(publicKey, privateKey, subject);
        } catch (GeneralSecurityException | IllegalArgumentException ex) {
            throw new IllegalStateException("Некорректная пара ключей VAPID");
        }
    }

    private static boolean validContact(String subject) {
        try {
            URI contact = URI.create(subject);
            return ("https".equals(contact.getScheme()) && contact.getHost() != null)
                    || ("mailto".equals(contact.getScheme()) && contact.getSchemeSpecificPart().contains("@"));
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }

    public boolean isEnabled() {
        return vapid != null;
    }

    public String getPublicKey() {
        return publicKey;
    }

    public HttpStatusCode send(Delivery delivery) {
        try {
            byte[] payload = mapper.writeValueAsBytes(PushMessage.from(delivery));
            HttpRequest request = vapid.prepare(delivery, payload);
            return client.post().uri(URI.create(delivery.getEndpoint()))
                    .headers(headers -> request.getHeaders().forEach(headers::set))
                    .body(request.getBody()).exchange((req, response) -> response.getStatusCode());
        } catch (GeneralSecurityException | IOException | JoseException ex) {
            throw new RestClientException("Не удалось подготовить Web Push", ex);
        }
    }

    private static final class Vapid extends AbstractPushService<Vapid> {
        Vapid(String publicKey, String privateKey, String subject) throws GeneralSecurityException {
            super(publicKey, privateKey, subject);
            if (!Utils.verifyKeyPair(getPrivateKey(), getPublicKey())) {
                throw new IllegalArgumentException("Несогласованные ключи VAPID");
            }
        }

        HttpRequest prepare(Delivery delivery, byte[] payload) throws GeneralSecurityException, IOException, JoseException {
            Notification notification = new Notification(delivery.getEndpoint(), delivery.getP256dh(),
                    delivery.getAuthSecret(), payload, (int) Duration.ofDays(1).toSeconds());
            return prepareRequest(notification, Encoding.AES128GCM);
        }
    }
}
