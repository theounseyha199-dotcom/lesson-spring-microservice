package kh.edu.istad.platform.payment;

import java.security.Principal;
import java.time.Instant;
import java.util.UUID;
import kh.edu.istad.platform.payment.client.BakongClient;
import kh.edu.istad.platform.payment.persistence.PaymentDocument;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.*;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

import static org.springframework.data.mongodb.core.query.Criteria.where;
import static org.springframework.data.mongodb.core.query.Query.query;

@RestController
@RequestMapping("/api/payments/{id}")
class Payments {
    private final MongoTemplate mongo;
    private final BakongClient client;
    private final Settlement settlement;

    Payments(MongoTemplate mongo, BakongClient client, Settlement settlement) {
        this.mongo = mongo;
        this.client = client;
        this.settlement = settlement;
    }

    private PaymentDocument owned(UUID id, Principal caller) {
        var payment = mongo.findOne(query(where("id").is(id.toString()).and("owner").is(caller.getName())),
                PaymentDocument.class);
        if (payment == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        return payment;
    }

    record View(String paymentId, String orderId, java.math.BigDecimal amount, String currency,
                String status, Instant expires, String qrUrl) {}

    @GetMapping({"", "/status"})
    View status(@PathVariable("id") UUID id, Principal caller) {
        var p = owned(id, caller);
        return new View(p.id(), p.orderId(), p.amount(), p.currency(), p.status(), p.expires(),
                "PENDING".equals(p.status()) ? "/api/payments/" + id + "/qr" : null);
    }

    @GetMapping("/qr")
    ResponseEntity<byte[]> qr(@PathVariable("id") UUID id, Principal caller) {
        var p = owned(id, caller);
        try {
            if ("PENDING".equals(p.status()) && p.md5() == null) {
                settlement.issue(p);
                p = owned(id, caller);
            }
            if (!"PENDING".equals(p.status()) || p.expires() == null || !p.expires().isAfter(Instant.now()))
                throw new ResponseStatusException(HttpStatus.GONE);
            return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                    .contentType(MediaType.valueOf("image/svg+xml")).body(client.image(id));
        } catch (RestClientException | IllegalStateException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "QR provider unavailable");
        }
    }

    @PostMapping("/cancel")
    View cancel(@PathVariable("id") UUID id, Principal caller) {
        var p = owned(id, caller);
        // A QR already shared with a customer cannot be revoked by changing MongoDB.
        var result = mongo.updateFirst(query(where("id").is(p.id()).and("status").is("PENDING")
                        .and("md5").is(null).and("issuing").ne(true)),
                Settlement.transition(p, "CANCELLED"), PaymentDocument.class);
        if (result.getModifiedCount() == 0)
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Only unissued pending payments can be cancelled");
        return status(id, caller);
    }
}
