package istad.ha.notificationservice.listener;


import lombok.RequiredArgsConstructor;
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

    }
}
