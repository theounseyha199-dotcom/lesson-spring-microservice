package kh.edu.istad.common.kafka.notification.model;

import java.time.Instant;

public record NotificationEvent(
        String key,
        String message,
        Instant occurredAt
) {

}
