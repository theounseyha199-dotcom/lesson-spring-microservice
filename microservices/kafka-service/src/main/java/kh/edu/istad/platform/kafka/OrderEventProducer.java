package kh.edu.istad.platform.kafka;

import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Service;

import java.util.concurrent.CompletableFuture;

@Service
public class OrderEventProducer {

    private final KafkaTemplate<String, String> kafka;

    public OrderEventProducer(KafkaTemplate<String, String> kafka) {
        this.kafka = kafka;
    }

    public CompletableFuture<SendResult<String, String>> send(
            String orderId, String message) {
        return kafka.send("order.created.v1", orderId, message);
    }
}
