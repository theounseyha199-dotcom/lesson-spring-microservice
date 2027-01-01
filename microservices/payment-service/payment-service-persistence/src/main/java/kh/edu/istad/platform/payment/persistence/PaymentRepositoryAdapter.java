package kh.edu.istad.platform.payment.persistence;

import kh.edu.istad.platform.payment.application.PaymentRepository;
import kh.edu.istad.platform.payment.domain.Payment;
import org.springframework.stereotype.Repository;

@Repository
public class PaymentRepositoryAdapter implements PaymentRepository {
    private final PaymentMongoRepository mongo;
    private final String currency;
    private final String recipient;
    public PaymentRepositoryAdapter(PaymentMongoRepository mongo,
            @org.springframework.beans.factory.annotation.Value("${bakong.currency}") String currency,
            @org.springframework.beans.factory.annotation.Value("${bakong.account}") String recipient) {
        this.mongo = mongo;
        if (!java.util.Set.of("KHR", "USD").contains(currency) || recipient.isBlank())
            throw new IllegalArgumentException("Configure Bakong currency and merchant account");
        this.currency = currency;
        this.recipient = recipient;
    }
    @Override public Payment save(Payment payment, String owner) {
        var entry = payment.creditEntry();
        var entryDoc = new PaymentDocument.CreditEntryDocument(entry.id().toString(),
                entry.customerId().toString(), entry.amount(), entry.type().name());
        var history = payment.history().stream().map(h ->
                new PaymentDocument.CreditHistoryDocument(h.creditEntryId().toString(),
                        h.action(), h.createdAt())).toList();
        mongo.save(new PaymentDocument(payment.id().toString(), payment.orderId().toString(),
                payment.customerId().toString(), payment.amount(), payment.status().name(),
                entryDoc, history, payment.createdAt(), owner, currency, recipient,
                null, null, java.time.Instant.now(), null, false));
        return payment;
    }
}
