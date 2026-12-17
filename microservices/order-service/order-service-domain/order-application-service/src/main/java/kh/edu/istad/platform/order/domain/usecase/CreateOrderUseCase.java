package kh.edu.istad.platform.order.domain.usecase;

import kh.edu.istad.common.domain.valueobject.OrderStatus;
import kh.edu.istad.platform.order.domain.dto.CreateOrderCommand;
import kh.edu.istad.platform.order.domain.entity.Order;
import kh.edu.istad.platform.order.domain.entity.OrderItem;
import kh.edu.istad.platform.order.domain.port.out.OrderRepository;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.UUID;

@Component
public class CreateOrderUseCase {
    private final OrderRepository repository;

    public CreateOrderUseCase(OrderRepository repository) {
        this.repository = repository;
    }

    public Order execute(CreateOrderCommand command) {
        if (command == null || command.items() == null) {
            throw new IllegalArgumentException("Order items are required");
        }

        var items = command.items().stream()
                .map(item -> {
                    if (item == null) {
                        throw new IllegalArgumentException("Order item is required");
                    }
                    return new OrderItem(item.productId(), item.quantity(), item.unitPrice());
                })
                .toList();
        var order = new Order(UUID.randomUUID(), command.customerId(), command.businessId(),
                command.deliveryAddress(), items, OrderStatus.PENDING, Instant.now());
        return repository.save(order);
    }
}
