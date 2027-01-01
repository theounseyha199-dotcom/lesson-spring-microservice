package kh.edu.istad.platform.payment.client;

import java.math.BigDecimal;
import java.util.UUID;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.service.annotation.*;

@HttpExchange("/v1/payments")
public interface BakongClient {
    record Request(UUID payment_id, BigDecimal amount, String currency) {}
    record Invoice(UUID payment_id, BigDecimal amount, String currency, String recipient, String md5, long expires) {}
    record Transaction(String hash, String toAccountId, String currency, BigDecimal amount) {}
    record Result(Integer responseCode, Transaction data) {}

    @PostExchange Invoice create(@RequestBody Request request);
    @GetExchange("/{id}/qr") byte[] image(@PathVariable("id") UUID id);
    @GetExchange("/{md5}") Result lookup(@PathVariable("md5") String md5);
}
