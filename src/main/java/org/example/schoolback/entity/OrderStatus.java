package org.example.schoolback.entity;

import lombok.Getter;

import java.util.Arrays;
import java.util.List;

@Getter
public enum OrderStatus {
    ORDERED(1),
    CONFIRMED(2),
    ISSUED(3),
    CANCELLED(2);

    private final int priority;

    OrderStatus(int priority) {
        this.priority = priority;
    }

    public List<OrderStatus> allowedPreviousStatuses() {
        return Arrays.stream(values())
                .filter(previous -> previous.priority + 1 == priority)
                .toList();
    }
}
