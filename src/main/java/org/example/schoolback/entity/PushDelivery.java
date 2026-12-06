package org.example.schoolback.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Entity
@Table(name = "push_deliveries")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PushDelivery {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "notification_id", nullable = false)
    private Notification notification;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "device_id", nullable = false)
    private PushDevice device;

    @Column(name = "next_attempt_at", nullable = false)
    private Instant nextAttemptAt;

    @Column(name = "ticket_id", columnDefinition = "text")
    private String ticketId;

    @Column(nullable = false)
    private int failures;

    public PushDelivery(Notification notification, PushDevice device, Instant nextAttemptAt) {
        this.notification = notification;
        this.device = device;
        this.nextAttemptAt = nextAttemptAt;
    }
}
