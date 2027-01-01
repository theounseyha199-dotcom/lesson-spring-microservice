package kh.edu.istad.platform.order.persistence.adapter;

import kh.edu.istad.platform.order.domain.entity.Order;
import kh.edu.istad.platform.order.domain.entity.OrderItem;
import kh.edu.istad.platform.order.domain.port.out.repository.OrderRepository;
import kh.edu.istad.platform.order.domain.valueobject.StreetAddress;
import kh.edu.istad.platform.order.persistence.entity.OrderAddressEntity;
import kh.edu.istad.platform.order.persistence.entity.OrderEntity;
import kh.edu.istad.platform.order.persistence.entity.OrderItemEntity;
import kh.edu.istad.platform.order.persistence.entity.OrderItemEntityId;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.r2dbc.core.R2dbcEntityTemplate;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.UUID;

@Component
@Slf4j
@RequiredArgsConstructor
public class OrderRepositoryAdapter implements OrderRepository {

    private final R2dbcEntityTemplate r2dbcEntityTemplate;

    @Override
    public Mono<Order> saveOrder(Order order) {
        UUID orderId = order.getId().Id();
        StreetAddress address = order.getDeliveryAddress();
        UUID addressId = address != null
                ? (address.id() != null ? address.id() : UUID.randomUUID())
                : null;

        Mono<Void> insertAddress = Mono.empty();
        if (address != null) {
            OrderAddressEntity addressEntity = new OrderAddressEntity();
            addressEntity.setId(addressId);
            addressEntity.setStreet(address.street());
            addressEntity.setPostalCode(address.postalCode());
            addressEntity.setCity(address.city());
            insertAddress = r2dbcEntityTemplate.insert(addressEntity).then();
        }

        OrderEntity orderEntity = new OrderEntity();
        orderEntity.setId(orderId);
        orderEntity.setBusinessId(order.getBusinessId().value());
        orderEntity.setCustomerId(order.getCustomerId().value());
        orderEntity.setPrice(order.getPrice().amount());
        orderEntity.setOrderStatus(order.getOrderStatus().name());
        orderEntity.setTrackingId(order.getTrackingId() != null ? order.getTrackingId().value() : null);
        orderEntity.setOrderAddressId(addressId);
        orderEntity.setFailureMessages(order.getFailureMessages() == null || order.getFailureMessages().isEmpty()
                ? ""
                : String.join(",", order.getFailureMessages()));

        List<OrderItem> items = order.getItems() == null ? List.of() : order.getItems();

        return insertAddress
                .then(r2dbcEntityTemplate.insert(orderEntity))
                .thenMany(Flux.fromIterable(items)
                        .index()
                        .concatMap(tuple -> {
                            OrderItem item = tuple.getT2();
                            int itemId = item.getId() != null ? item.getId().value() : (int) (tuple.getT1() + 1);
                            OrderItemEntity itemEntity = new OrderItemEntity();
                            itemEntity.setOrderItemEntityId(new OrderItemEntityId(itemId, orderId));
                            itemEntity.setProductId(item.getProduct().getId().id());
                            itemEntity.setQuantity(item.getQuantity());
                            itemEntity.setPrice(item.getPrice().amount());
                            itemEntity.setSubTotal(item.getSubTotal().amount());
                            return r2dbcEntityTemplate.insert(itemEntity);
                        }))
                .then(Mono.just(order));
    }
}
