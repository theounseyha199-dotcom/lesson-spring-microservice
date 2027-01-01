package kh.edu.istad.platform.order.checkout;

import kh.edu.istad.platform.order.persistence.entity.OrderDocument;
import kh.edu.istad.platform.order.persistence.entity.OrderItemDocument;
import kh.edu.istad.platform.order.persistence.repository.SpringDataOrderMongoRepository;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/orders")
public class OrderQueryController {
    private final SpringDataOrderMongoRepository orders;

    public OrderQueryController(SpringDataOrderMongoRepository orders) {
        this.orders = orders;
    }

    @GetMapping
    public List<OrderDetailResponse> list(
            @RequestParam(name = "customerId", required = false) UUID customerId
    ) {
        return orders.findAll().stream()
                .filter(o -> customerId == null || customerId.equals(o.getCustomerId()))
                .sorted(Comparator.comparing(
                        OrderDocument::getCreatedAt,
                        Comparator.nullsLast(Comparator.reverseOrder())
                ))
                .map(OrderDetailResponse::from)
                .toList();
    }

    @GetMapping("/{orderId}")
    public OrderDetailResponse getById(@PathVariable("orderId") UUID orderId) {
        var doc = orders.findById(orderId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found"));
        return OrderDetailResponse.from(doc);
    }

    @RequestMapping(value = "/{orderId}/pay", method = {RequestMethod.PATCH, RequestMethod.POST})
    public OrderDetailResponse markPaid(
            @PathVariable("orderId") UUID orderId,
            @RequestBody(required = false) MarkOrderPaidRequest request
    ) {
        var doc = orders.findById(orderId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found"));

        String paymentRef = request != null && request.paymentId() != null && !request.paymentId().isBlank()
                ? request.paymentId().trim()
                : (request != null && request.transactionRef() != null && !request.transactionRef().isBlank()
                        ? request.transactionRef().trim()
                        : "paid");

        if ("PAID".equalsIgnoreCase(doc.getStatus())) {
            if (paymentRef.equals(doc.getPaymentId())) {
                return OrderDetailResponse.from(doc);
            }
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Order has already been paid");
        }

        if (!"PENDING".equalsIgnoreCase(doc.getStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Order cannot be marked paid from status " + doc.getStatus()
            );
        }

        long updated = orders.markPaid(doc.getId(), doc.getCustomerId(), doc.getTotal(), paymentRef);
        if (updated == 0) {
            var latest = orders.findById(orderId).orElse(doc);
            if ("PAID".equalsIgnoreCase(latest.getStatus()) && paymentRef.equals(latest.getPaymentId())) {
                return OrderDetailResponse.from(latest);
            }
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Order is already paid or no longer pending");
        }

        var refreshed = orders.findById(orderId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found"));
        return OrderDetailResponse.from(refreshed);
    }

    public record MarkOrderPaidRequest(String paymentId, String transactionRef) {}

    public record OrderItemView(UUID productId, int quantity, BigDecimal unitPrice, BigDecimal subtotal) {
        static OrderItemView from(OrderItemDocument item) {
            BigDecimal sub = item.getUnitPrice() == null
                    ? BigDecimal.ZERO
                    : item.getUnitPrice().multiply(BigDecimal.valueOf(item.getQuantity()));
            return new OrderItemView(item.getProductId(), item.getQuantity(), item.getUnitPrice(), sub);
        }
    }

    public record OrderDetailResponse(
            UUID orderId,
            UUID customerId,
            UUID businessId,
            String deliveryAddress,
            BigDecimal total,
            String status,
            String paymentId,
            Instant createdAt,
            List<OrderItemView> items
    ) {
        static OrderDetailResponse from(OrderDocument doc) {
            List<OrderItemView> mappedItems = doc.getItems() == null
                    ? List.of()
                    : doc.getItems().stream().map(OrderItemView::from).toList();
            return new OrderDetailResponse(
                    doc.getId(),
                    doc.getCustomerId(),
                    doc.getBusinessId(),
                    doc.getDeliveryAddress(),
                    doc.getTotal(),
                    doc.getStatus(),
                    doc.getPaymentId(),
                    doc.getCreatedAt(),
                    mappedItems
            );
        }
    }
}
