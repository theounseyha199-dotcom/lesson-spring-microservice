package kh.edu.istad.platform.order.domain.usecase;

import kh.edu.istad.common.domain.valueobject.BusinessId;
import kh.edu.istad.common.domain.valueobject.CustomerId;
import kh.edu.istad.common.domain.valueobject.Money;
import kh.edu.istad.common.domain.valueobject.ProductId;
import kh.edu.istad.platform.order.domain.dto.CreateOrderCommand;
import kh.edu.istad.platform.order.domain.entity.Order;
import kh.edu.istad.platform.order.domain.entity.OrderItem;
import kh.edu.istad.platform.order.domain.entity.Product;
import kh.edu.istad.platform.order.domain.port.out.OrderRepository;
import kh.edu.istad.platform.order.domain.valueobject.StreetAddress;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Component
public class CreateOrderUseCase {
    private final OrderRepository repository;

    public CreateOrderUseCase(OrderRepository repository) {
        this.repository = repository;
    }

    public Order execute(CreateOrderCommand command) {
        if (command == null || command.items() == null || command.items().isEmpty()) {
            throw new IllegalArgumentException("Order items are required");
        }
        Objects.requireNonNull(command.customerId(), "customerId is required");
        Objects.requireNonNull(command.businessId(), "businessId is required");
        if (command.deliveryAddress() == null || command.deliveryAddress().isBlank()) {
            throw new IllegalArgumentException("Delivery address is required");
        }

        var items = command.items().stream()
                .map(item -> {
                    if (item == null || item.productId() == null || item.unitPrice() == null
                            || item.quantity() <= 0 || item.unitPrice().signum() <= 0) {
                        throw new IllegalArgumentException("Order item is invalid");
                    }
                    Money unitPrice = new Money(item.unitPrice());
                    Product product = Product.builder()
                            .id(new ProductId(item.productId()))
                            .price(unitPrice)
                            .build();
                    return OrderItem.builder()
                            .product(product)
                            .quantity(item.quantity())
                            .price(unitPrice)
                            .subTotal(unitPrice.multiply(item.quantity()))
                            .build();
                })
                .toList();

        Money total = items.stream()
                .map(OrderItem::getSubTotal)
                .reduce(Money.ZERO, Money::add);

        var order = Order.builder()
                .customerId(new CustomerId(command.customerId()))
                .businessId(new BusinessId(command.businessId()))
                .deliveryAddress(new StreetAddress(UUID.randomUUID(), command.deliveryAddress().trim(), null, null))
                .price(new Money(total.amount() != null ? total.amount() : BigDecimal.ZERO))
                .items(items)
                .createdAt(Instant.now())
                .build();
        order.initializeOrder();
        return repository.save(order);
    }
}
