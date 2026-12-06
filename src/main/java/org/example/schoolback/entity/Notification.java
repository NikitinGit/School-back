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
@Table(name = "notifications")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Notification {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "event_type", nullable = false, length = 40)
    private String type;

    @Column(name = "task_id", nullable = false)
    private long taskId;

    @Column(name = "answer_id", nullable = false)
    private long answerId;

    @Column(nullable = false, columnDefinition = "text")
    private String title;

    @Column(nullable = false, columnDefinition = "text")
    private String body;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "is_read", nullable = false)
    private boolean read;

    public static Notification forAcceptedAnswer(TaskAnswer answer, Instant createdAt) {
        Notification notification = new Notification();
        notification.user = answer.getStudent();
        notification.type = "TASK_ANSWER_ACCEPTED";
        notification.taskId = answer.getTask().getId();
        notification.answerId = answer.getId();
        notification.title = "Ответ принят";
        notification.body = "Преподаватель принял ваш ответ на задачу «" + answer.getTask().getTitle() + "».";
        notification.createdAt = createdAt;
        return notification;
    }
}
