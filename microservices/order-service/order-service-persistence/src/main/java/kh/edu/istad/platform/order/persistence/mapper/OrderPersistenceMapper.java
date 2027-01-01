package kh.edu.istad.platform.order.persistence.mapper;

import kh.edu.istad.common.domain.valueobject.BusinessId;
import kh.edu.istad.common.domain.valueobject.CustomerId;
import kh.edu.istad.common.domain.valueobject.Money;
import kh.edu.istad.common.domain.valueobject.OrderId;
import kh.edu.istad.common.domain.valueobject.OrderStatus;
import kh.edu.istad.common.domain.valueobject.ProductId;
import kh.edu.istad.platform.order.domain.entity.Order;
import kh.edu.istad.platform.order.domain.entity.OrderItem;
import kh.edu.istad.platform.order.domain.entity.Product;
import kh.edu.istad.platform.order.domain.valueobject.StreetAddress;
import kh.edu.istad.platform.order.persistence.entity.OrderDocument;
import kh.edu.istad.platform.order.persistence.entity.OrderItemDocument;
import org.springframework.stereotype.Component;

@Component
public class OrderPersistenceMapper {
    public OrderDocument toEntity(Order order) {
        var items = order.getItems().stream()
                .map(item -> new OrderItemDocument(
                        item.getProduct().getId().id(),
                        item.getQuantity(),
                        item.getPrice().amount()))
                .toList();
        String deliveryAddress = order.getDeliveryAddress() == null ? null : order.getDeliveryAddress().street();
        return new OrderDocument(
                order.getId().Id(),
                order.getCustomerId().value(),
                order.getBusinessId().value(),
                deliveryAddress,
                order.getPrice().amount(),
                order.getOrderStatus().name(),
                order.getCreatedAt(),
                items);
    }

    public Order toDomain(OrderDocument entity) {
        var items = entity.getItems().stream()
                .map(item -> {
                    Money unitPrice = new Money(item.getUnitPrice());
                    return OrderItem.builder()
                            .product(Product.builder()
                                    .id(new ProductId(item.getProductId()))
                                    .price(unitPrice)
                                    .build())
                            .quantity(item.getQuantity())
                            .price(unitPrice)
                            .subTotal(unitPrice.multiply(item.getQuantity()))
                            .build();
                })
                .toList();
        return Order.builder()
                .id(new OrderId(entity.getId()))
                .customerId(new CustomerId(entity.getCustomerId()))
                .businessId(new BusinessId(entity.getBusinessId()))
                .deliveryAddress(new StreetAddress(null, entity.getDeliveryAddress(), null, null))
                .price(new Money(entity.getTotal()))
                .items(items)
                .orderStatus(OrderStatus.valueOf(entity.getStatus()))
                .createdAt(entity.getCreatedAt())
                .build();
    }
}
