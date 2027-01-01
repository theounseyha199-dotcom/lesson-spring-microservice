package kh.edu.istad.platform.payment.restapi;

import kh.edu.istad.platform.payment.application.CreatePaymentCommand;
import kh.edu.istad.platform.payment.application.CreatePaymentUseCase;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {
    @org.springframework.beans.factory.annotation.Value("${bakong.currency}")
    private String currency;
    private final CreatePaymentUseCase createPayment;
    public PaymentController(CreatePaymentUseCase createPayment) { this.createPayment = createPayment; }
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PaymentResponse create(@Valid @RequestBody CreatePaymentRequest request) {
        if ("KHR".equals(currency) && (request.amount().compareTo(BigDecimal.valueOf(100)) < 0
                || request.amount().stripTrailingZeros().scale() > 0))
            throw new IllegalArgumentException("KHR requires whole amounts of at least 100");
        var payment = createPayment.execute(new CreatePaymentCommand(request.orderId(),
                request.customerId(), request.amount(), request.owner()));
        return new PaymentResponse(payment.id(), payment.orderId(), payment.customerId(),
                payment.amount(), payment.status().name(), payment.createdAt(),
                "/api/payments/" + payment.id() + "/qr", currency);
    }
    public record PaymentResponse(UUID paymentId, UUID orderId, UUID customerId,
                                  BigDecimal amount, String status, Instant createdAt, String qrUrl, String currency) {}
}
