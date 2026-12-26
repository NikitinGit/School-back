package org.example.schoolback.controller;

import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.example.schoolback.dto.request.WebPushSubscriptionRequest;
import org.example.schoolback.dto.response.NotificationResponse;
import org.example.schoolback.service.NotificationService;
import org.example.schoolback.service.WebPushClient;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
@PreAuthorize("hasRole('STUDENT')")
@RequiredArgsConstructor
public class NotificationController {
    private final NotificationService notificationService;
    private final WebPushClient webPushClient;

    public record DeviceRequest(
            @NotBlank(message = "Укажите токен устройства")
            @Size(max = 255, message = "Токен устройства должен содержать не более {max} символов")
            @Pattern(regexp = "(?:Expo|Exponent)PushToken\\[[A-Za-z0-9_-]+\\]", message = "Неверный формат токена Expo")
            String token,
            @NotBlank(message = "Укажите платформу устройства")
            @Pattern(regexp = "android|ios", message = "В поле platform укажите android или ios")
            String platform) {}

    public record RegisteredDevice(long id) {}
    public record VapidPublicKey(String publicKey) {}

    @GetMapping("/web-push/public-key")
    @Operation(summary = "Получить публичный ключ VAPID для подписки браузера")
    public ResponseEntity<VapidPublicKey> webPushPublicKey() {
        if (!webPushClient.isEnabled()) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).build();
        }
        return ResponseEntity.ok(new VapidPublicKey(webPushClient.getPublicKey()));
    }

    @PutMapping("/web-push-subscriptions")
    @Operation(summary = "Привязать подписку браузера к текущему ученику")
    public ResponseEntity<RegisteredDevice> registerWeb(@Valid @RequestBody WebPushSubscriptionRequest request) {
        if (!webPushClient.isEnabled()) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).build();
        }
        return ResponseEntity.ok(new RegisteredDevice(notificationService.registerWebSubscription(request)));
    }

    @DeleteMapping("/web-push-subscriptions/{id}")
    @Operation(summary = "Отвязать браузер ученика при выходе")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeWeb(@PathVariable long id) {
        notificationService.removeWebSubscription(id);
    }

    @PutMapping("/push-devices")
    @Operation(summary = "Привязать Expo-токен устройства к текущему ученику")
    public RegisteredDevice register(@Valid @RequestBody DeviceRequest request) {
        return new RegisteredDevice(notificationService.registerDevice(request.token(), request.platform()));
    }

    @DeleteMapping("/push-devices/{id}")
    @Operation(summary = "Отвязать устройство ученика при выходе")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(@PathVariable long id) {
        notificationService.removeDevice(id);
    }

    @GetMapping("/notifications")
    @Operation(summary = "Прочитать уведомления текущего ученика, начиная с новых",
            description = "Для следующей страницы передайте id последнего полученного уведомления в beforeId.")
    public List<NotificationResponse> inbox(@RequestParam(required = false) @Positive Long beforeId,
                                            @RequestParam(defaultValue = "20") @Positive @Max(100) int limit) {
        return notificationService.inbox(beforeId == null ? Long.MAX_VALUE : beforeId, limit);
    }

    @PutMapping("/notifications/{id}/read")
    @Operation(summary = "Отметить своё уведомление как прочитанное")
    public ResponseEntity<Void> markRead(@PathVariable long id) {
        return notificationService.markRead(id) ? ResponseEntity.noContent().build() : ResponseEntity.notFound().build();
    }
}
