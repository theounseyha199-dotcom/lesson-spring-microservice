package kh.edu.istad.platform.kafka.demo;

import kh.edu.istad.platform.kafka.OrderEventProducer;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("demo")
public class PartitionDemoRunner implements CommandLineRunner {

    private final OrderEventProducer producer;

    public PartitionDemoRunner(OrderEventProducer producer) {
        this.producer = producer;
    }

    @Override
    public void run(String... args) throws Exception {
        for (int i = 1; i <= 9; i++) {
            String customerId = "customer-" + ((i - 1) % 3 + 1);
            String message = "Order " + i + " for " + customerId;

            var result = producer.send(customerId, message).get();
            var metadata = result.getRecordMetadata();

            System.out.printf(
                    "SENT key=%s partition=%d offset=%d%n",
                    customerId, metadata.partition(), metadata.offset()
            );
        }
    }
}