package kh.edu.istad.platform.order.messaging.publisher;

import kh.edu.istad.platform.order.domain.message.MessagePublisher;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class MessagePublisherKafkaAdapter implements MessagePublisher {

    private final KafkaTemplate<String, String> kafkaTemplate;

    public MessagePublisherKafkaAdapter(KafkaTemplate<String, String> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    @Override
    public void publish(String message) {
        kafkaTemplate.send("order-message-event", UUID.randomUUID().toString(), message).join();
    }
}
