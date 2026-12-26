package org.example.schoolback.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import nl.martijndwars.webpush.Utils;

import java.net.URI;
import java.net.URISyntaxException;
import java.security.GeneralSecurityException;
import java.util.Base64;

public record WebPushSubscriptionRequest(
        @NotBlank(message = "Укажите адрес службы Web Push")
        @Size(max = 2048, message = "Адрес службы Web Push должен содержать не более {max} символов")
        String endpoint,
        @NotNull(message = "Укажите ключи подписки Web Push") @Valid Keys keys) {

    public record Keys(
            @NotBlank(message = "Укажите ключ p256dh")
            @Size(max = 88, message = "Ключ p256dh должен содержать не более {max} символов")
            String p256dh,
            @NotBlank(message = "Укажите ключ auth")
            @Size(max = 24, message = "Ключ auth должен содержать не более {max} символов")
            String auth) {}

    public void validate() {
        try {
            URI uri = new URI(endpoint).parseServerAuthority();
            String host = uri.getHost();
            if (!"https".equals(uri.getScheme()) || host == null || !isPushProvider(host)
                    || uri.getRawUserInfo() != null || uri.getRawFragment() != null
                    || (uri.getPort() != -1 && uri.getPort() != 443) || uri.getRawPath().length() < 2
                    || !endpoint.equals(uri.toASCIIString())) {
                throw new IllegalArgumentException("Некорректный адрес службы Web Push");
            }
        } catch (URISyntaxException ex) {
            throw new IllegalArgumentException("Некорректный адрес службы Web Push");
        }
        try {
            byte[] point = Base64.getUrlDecoder().decode(keys.p256dh());
            if (point.length != 65 || point[0] != 4 || Base64.getUrlDecoder().decode(keys.auth()).length != 16) {
                throw new IllegalArgumentException();
            }
            Utils.loadPublicKey(point);
        } catch (GeneralSecurityException | IllegalArgumentException ex) {
            throw new IllegalArgumentException("Некорректные ключи подписки Web Push");
        }
    }

    private static boolean isPushProvider(String host) {
        return host.equals("fcm.googleapis.com") || host.endsWith(".push.services.mozilla.com")
                || host.endsWith(".push.apple.com") || host.endsWith(".notify.windows.com");
    }
}
