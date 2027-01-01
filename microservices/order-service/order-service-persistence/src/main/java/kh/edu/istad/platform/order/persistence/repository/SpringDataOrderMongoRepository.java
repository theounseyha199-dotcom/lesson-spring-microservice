package kh.edu.istad.platform.order.persistence.repository;

import kh.edu.istad.platform.order.persistence.entity.OrderDocument;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.UUID;

public interface SpringDataOrderMongoRepository extends MongoRepository<OrderDocument, UUID> {
    @org.springframework.data.mongodb.repository.Query("{ '_id': ?0, 'customerId': ?1, 'total': ?2, 'status': 'PENDING' }")
    @org.springframework.data.mongodb.repository.Update("{ '$set': { 'status': 'PAID', 'paymentId': ?3 } }")
    long markPaid(UUID orderId, UUID customerId, java.math.BigDecimal total, String paymentId);
}
