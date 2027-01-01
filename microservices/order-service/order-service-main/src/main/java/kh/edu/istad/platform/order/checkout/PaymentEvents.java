package kh.edu.istad.platform.order.checkout;

import java.math.BigDecimal;
import java.util.UUID;
import kh.edu.istad.platform.order.persistence.repository.SpringDataOrderMongoRepository;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
class PaymentEvents {
    private final SpringDataOrderMongoRepository orders;

    PaymentEvents(SpringDataOrderMongoRepository orders) {
        this.orders = orders;
    }

    @KafkaListener(topics = "payments.completed.v1", groupId = "order-payment-v1",
            properties = {"auto.offset.reset=earliest",
                    "key.deserializer=org.apache.kafka.common.serialization.StringDeserializer",
                    "value.deserializer=org.apache.kafka.common.serialization.StringDeserializer"})
    void completed(ConsumerRecord<String, String> event) {
        var fields = event.value().split("[|]", -1);
        if (fields.length != 3) throw new IllegalArgumentException("Malformed payment event");
        var order = UUID.fromString(fields[0]);
        var customer = UUID.fromString(fields[1]);
        var amount = new BigDecimal(fields[2]);
        var payment = UUID.fromString(event.key());
        if (orders.markPaid(order, customer, amount, payment.toString()) == 0) {
            var current = orders.findById(order).orElseThrow();
            if (!"PAID".equals(current.getStatus()) || !customer.equals(current.getCustomerId())
                    || amount.compareTo(current.getTotal()) != 0)
                throw new IllegalStateException("Unmatched payment " + payment);
        }
    }
}
