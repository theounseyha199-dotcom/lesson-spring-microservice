package istad.ha.notificationservice.listener;

import istad.ha.notificationservice.TelegramNotificationSender;
import org.jspecify.annotations.Nullable;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class MessageEventListener {
    private final TelegramNotificationSender sender;

    public MessageEventListener(@Nullable TelegramNotificationSender sender) {
        this.sender = sender;
    }

    @KafkaListener(
            topics = "order-message-event",
            groupId = "${spring.application.name}"
    )
    public void listen(String message) {
        log.info("Received message: {}", message);
        if (sender != null) {
            sender.send(message);
        }
    }

}
