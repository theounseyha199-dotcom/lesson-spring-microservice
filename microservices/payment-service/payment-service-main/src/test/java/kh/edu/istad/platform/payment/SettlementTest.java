package kh.edu.istad.platform.payment;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import kh.edu.istad.platform.payment.client.BakongClient;
import kh.edu.istad.platform.payment.persistence.PaymentDocument;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.support.RestClientAdapter;
import org.springframework.web.service.invoker.HttpServiceProxyFactory;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class SettlementTest {
    private final PaymentDocument p = new PaymentDocument(UUID.randomUUID().toString(), "order",
            "customer", new BigDecimal("2.50"), "PENDING", null, List.of(), Instant.now(),
            "alice", "USD", "shop@bank", "a".repeat(32), Instant.now(), Instant.now(), null, false);

    private boolean accepts(int code, String hash, String recipient, String currency, String amount) {
        return Settlement.verified(p, new BakongClient.Result(code, new BakongClient.Transaction(
                hash, recipient, currency, new BigDecimal(amount))));
    }

    @Test void validatesSettlement() {
        var hash = "a".repeat(64);
        assertTrue(accepts(0, hash, "shop@bank", "USD", "2.5"));
        assertFalse(accepts(1, hash, "shop@bank", "USD", "2.5"));
        assertFalse(accepts(0, hash, "other@bank", "USD", "2.5"));
        assertFalse(accepts(0, hash, "shop@bank", "KHR", "2.5"));
        assertFalse(accepts(0, hash, "shop@bank", "USD", "2.51"));
        assertFalse(accepts(0, "", "shop@bank", "USD", "2.5"));
        assertFalse(Settlement.verified(p, new BakongClient.Result(0, null)));
    }

    @Test void fastApiContract() {
        var builder = RestClient.builder().baseUrl("http://local");
        var server = MockRestServiceServer.bindTo(builder).build();
        var api = HttpServiceProxyFactory.builderFor(RestClientAdapter.create(builder.build()))
                .build().createClient(BakongClient.class);
        server.expect(requestTo("http://local/v1/payments"))
                .andExpect(method(org.springframework.http.HttpMethod.POST))
                .andExpect(content().json("""
                        {"payment_id":"%s","amount":2.50,"currency":"USD"}
                        """.formatted(p.id())))
                .andRespond(withSuccess("""
                        {"payment_id":"%s","amount":"2.5","currency":"USD","recipient":"shop@bank",
                         "md5":"%s","expires":1900000000,"qr_image":"data:image/svg+xml;base64,..."}
                        """.formatted(p.id(), p.md5()), MediaType.APPLICATION_JSON));
        server.expect(requestTo("http://local/v1/payments/" + p.id() + "/qr"))
                .andRespond(withSuccess("<svg/>", MediaType.valueOf("image/svg+xml")));
        server.expect(requestTo("http://local/v1/payments/" + p.md5()))
                .andRespond(withSuccess("""
                        {"responseCode":0,"data":{"hash":"%s","toAccountId":"shop@bank",
                        "amount":2.5,"currency":"USD","fromAccountId":"payer@bank"}}
                        """.formatted("b".repeat(64)), MediaType.APPLICATION_JSON));
        var id = UUID.fromString(p.id());
        var invoice = api.create(new BakongClient.Request(id, p.amount(), "USD"));
        assertEquals(id, invoice.payment_id());
        assertEquals(p.recipient(), invoice.recipient());
        assertArrayEquals("<svg/>".getBytes(), api.image(id));
        assertTrue(Settlement.verified(p, api.lookup(invoice.md5())));
        server.verify();
    }
}
