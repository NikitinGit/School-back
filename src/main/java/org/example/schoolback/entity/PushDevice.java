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
import lombok.Getter;

@Entity
@Table(name = "push_devices")
@Getter
public class PushDevice {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "expo_token", unique = true)
    private String token;

    @Column(unique = true, length = 2048)
    private String endpoint;

    @Column(length = 88)
    private String p256dh;

    @Column(name = "auth_secret", length = 24)
    private String authSecret;

    @Column(nullable = false, length = 7)
    private String platform;
}
