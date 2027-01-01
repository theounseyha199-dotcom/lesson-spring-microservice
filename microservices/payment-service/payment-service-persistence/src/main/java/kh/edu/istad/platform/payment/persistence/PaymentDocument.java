package kh.edu.istad.platform.payment.persistence;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import org.springframework.data.mongodb.core.mapping.FieldType;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Document("payments")
public record PaymentDocument(@Id String id, String orderId, String customerId,
                              @Field(targetType = FieldType.DECIMAL128) BigDecimal amount, String status, CreditEntryDocument creditEntry,
                              List<CreditHistoryDocument> history, Instant createdAt, String owner, String currency, String recipient,
                              String md5, Instant expires, Instant nextCheck, String transactionHash,
                              Boolean publishPending) {
    public record CreditEntryDocument(String id, String customerId, @Field(targetType = FieldType.DECIMAL128) BigDecimal amount, String type) {}
    public record CreditHistoryDocument(String creditEntryId, String action, Instant createdAt) {}
}
