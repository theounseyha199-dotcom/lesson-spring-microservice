package kh.edu.istad.platform.payment;

import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import kh.edu.istad.platform.payment.client.BakongClient;
import kh.edu.istad.platform.payment.persistence.PaymentDocument;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.Index;
import org.springframework.data.mongodb.core.query.*;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.*;
import org.springframework.stereotype.Component;

import static org.springframework.data.mongodb.core.query.Criteria.where;
import static org.springframework.data.mongodb.core.query.Query.query;

@Component
@EnableScheduling
class Settlement {
    private static final org.slf4j.Logger LOG = LoggerFactory.getLogger(Settlement.class);
    private final MongoTemplate mongo;
    private final BakongClient client;
    private final KafkaTemplate<String, String> kafka;
    private final long interval;

    Settlement(MongoTemplate mongo, BakongClient client, KafkaTemplate<String, String> kafka,
               @Value("${bakong.poll-ms}") long interval) {
        this.mongo = mongo;
        this.client = client;
        this.kafka = kafka;
        this.interval = interval;
    }

    @jakarta.annotation.PostConstruct
    void indexes() {
        var indexes = mongo.indexOps(PaymentDocument.class);
        indexes.createIndex(new Index().on("transactionHash", Sort.Direction.ASC).unique().sparse());
        indexes.createIndex(new Index().on("status", Sort.Direction.ASC).on("nextCheck", Sort.Direction.ASC));
    }

    private Query pending(PaymentDocument p) {
        return query(where("id").is(p.id()).and("status").is("PENDING"));
    }

    static Update transition(PaymentDocument p, String status) {
        var entry = new PaymentDocument.CreditHistoryDocument(p.creditEntry().id(), status, Instant.now());
        return new Update().set("status", status).push("history", entry).unset("nextCheck");
    }

    void issue(PaymentDocument p) {
        if (mongo.updateFirst(pending(p).addCriteria(where("md5").is(null)),
                new Update().set("issuing", true), PaymentDocument.class).getMatchedCount() == 0) return;
        var request = new BakongClient.Request(UUID.fromString(p.id()), p.amount(), p.currency());
        var invoice = client.create(request);
        if (invoice == null || !request.payment_id().equals(invoice.payment_id())
                || !p.recipient().equals(invoice.recipient())
                || !p.currency().equals(invoice.currency()) || invoice.amount() == null
                || p.amount().compareTo(invoice.amount()) != 0 || invoice.md5() == null
                || !invoice.md5().matches("[0-9a-f]{32}") || invoice.expires() <= Instant.now().getEpochSecond())
            throw new IllegalStateException("Invalid KHQR invoice");
        mongo.updateFirst(pending(p).addCriteria(where("md5").is(null)), new Update()
                .set("md5", invoice.md5()).set("expires", Instant.ofEpochSecond(invoice.expires()))
                .unset("issuing"), PaymentDocument.class);
    }

    static boolean verified(PaymentDocument p, BakongClient.Result result) {
        if (result == null || !Integer.valueOf(0).equals(result.responseCode())) return false;
        var tx = result.data();
        return tx != null && tx.hash() != null && tx.hash().matches("[a-fA-F0-9]{64}")
                && p.recipient() != null && !p.recipient().isBlank() && p.recipient().equals(tx.toAccountId())
                && p.currency().equals(tx.currency()) && tx.amount() != null && p.amount().compareTo(tx.amount()) == 0;
    }

    @Scheduled(fixedDelayString = "${bakong.poll-ms}")
    void poll() {
        var due = query(where("status").is("PENDING").and("nextCheck").lte(Instant.now()))
                .with(Sort.by("nextCheck")).limit(30);
        for (var p : mongo.find(due, PaymentDocument.class)) {
            try {
                // Claim the slot before network I/O. A crashed worker leaves a retryable payment.
                if (mongo.updateFirst(pending(p).addCriteria(where("nextCheck").is(p.nextCheck())),
                        new Update().set("nextCheck", Instant.now().plusMillis(interval)),
                        PaymentDocument.class).getModifiedCount() == 0) continue;
                if (p.md5() == null) {
                    if (p.createdAt().plusSeconds(86400).isBefore(Instant.now()))
                        review(p);
                    else issue(p);
                    continue;
                }
                var result = client.lookup(p.md5());
                if (verified(p, result)) {
                    mongo.updateFirst(pending(p), transition(p, "COMPLETED")
                            .set("transactionHash", result.data().hash().toLowerCase(java.util.Locale.ROOT))
                            .set("publishPending", true), PaymentDocument.class);
                } else if ((result != null && Integer.valueOf(0).equals(result.responseCode()))
                        || Instant.now().isAfter(p.expires().plusSeconds(300))) {
                    review(p);
                }
            } catch (RuntimeException ex) {
                LOG.warn("Payment {} verification deferred ({})", p.id(), ex.getClass().getSimpleName());
            }
        }
    }

    private void review(PaymentDocument p) {
        mongo.updateFirst(pending(p), transition(p, "REVIEW_REQUIRED"), PaymentDocument.class);
    }

    // The publication flag and payment completion are persisted in one atomic MongoDB update.
    @Scheduled(fixedDelayString = "${bakong.poll-ms}")
    void publish() {
        for (var p : mongo.find(query(where("publishPending").is(true)).limit(50), PaymentDocument.class)) {
            try {
                kafka.send("payments.completed.v1", p.id(),
                        p.orderId() + "|" + p.customerId() + "|" + p.amount().toPlainString())
                        .get(10, TimeUnit.SECONDS);
                mongo.updateFirst(query(where("id").is(p.id())), new Update().set("publishPending", false),
                        PaymentDocument.class);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            } catch (Exception e) {
                LOG.warn("Payment {} publication deferred ({})", p.id(), e.getClass().getSimpleName());
                return;
            }
        }
    }
}
