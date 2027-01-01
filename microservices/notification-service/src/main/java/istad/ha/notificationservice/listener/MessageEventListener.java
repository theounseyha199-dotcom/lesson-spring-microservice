package istad.ha.notificationservice.listener;

import istad.ha.notificationservice.TelegramNotificationSender;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@Slf4j
@RequiredArgsConstructor
public class MessageEventListener {

    @KafkaListener(
            topics = "order-message-event",
            groupId = "${spring.application.name}"
    )
    public void listen(String message) {
        log.info("Received message: {}", message);
        // Send call notification
        // channel: SMS, Email, Slack, Telegram
    }

}