package kh.edu.istad.platform.kafka;

import org.slf4j.Logger;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class OrderEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(OrderEventConsumer.class);

    @KafkaListener(
            topics = {"order.created.v1", "order-message-event"},
            concurrency = "${demo.consumer-concurrency:1}"
    )

    public void receive(ConsumerRecord<String, String> record) {
        log.info("Received order event: topic={} partition={} offset={} key={} value={}",
                record.topic(), record.partition(), record.offset(), record.key(), record.value());
    }

}
