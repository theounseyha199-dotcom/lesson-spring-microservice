package kh.edu.istad.platform.order.domain.mapper;

import kh.edu.istad.common.domain.valueobject.BusinessId;
import kh.edu.istad.common.domain.valueobject.CustomerId;
import kh.edu.istad.common.domain.valueobject.Money;
import kh.edu.istad.common.domain.valueobject.OrderId;
import kh.edu.istad.common.domain.valueobject.ProductId;
import kh.edu.istad.platform.order.domain.command.CreateOrderCommand;
import kh.edu.istad.platform.order.domain.command.CreateOrderResult;
import kh.edu.istad.platform.order.domain.entity.Business;
import kh.edu.istad.platform.order.domain.entity.Order;
import kh.edu.istad.platform.order.domain.entity.OrderItem;
import kh.edu.istad.platform.order.domain.entity.Product;
import kh.edu.istad.platform.order.domain.valueobject.StreetAddress;
import kh.edu.istad.platform.order.domain.valueobject.TrackingId;
import org.mapstruct.Mapper;

import java.util.List;
import java.util.UUID;

@Mapper(componentModel = "spring")
public interface OrderDomainMapper {

    CreateOrderResult toResult(Order order);

    default UUID toUUID(OrderId vo) {
        return vo == null ? null : vo.Id();
    }

    default UUID toUUID(BusinessId vo) {
        return vo == null ? null : vo.value();
    }

    default UUID toUUID(CustomerId vo) {
        return vo == null ? null : vo.value();
    }

    default UUID toUUID(TrackingId vo) {
        return vo == null ? null : vo.value();
    }

    default Business toBusiness(CreateOrderCommand createOrderCommand) {
        List<Product> products = createOrderCommand.items() == null
                ? List.of()
                : createOrderCommand.items().stream()
                .map(item -> Product.builder()
                        .id(new ProductId(item.productId()))
                        .price(new Money(item.price()))
                        .build())
                .toList();
        return Business.builder()
                .id(new BusinessId(createOrderCommand.businessId()))
                .products(products)
                .build();
    }

    default Order toDomain(CreateOrderCommand command) {
        List<OrderItem> items = command.items() == null
                ? List.of()
                : command.items().stream()
                .map(item -> OrderItem.builder()
                        .product(Product.builder()
                                .id(new ProductId(item.productId()))
                                .price(new Money(item.price()))
                                .build())
                        .quantity(item.quantity())
                        .price(new Money(item.price()))
                        .subTotal(new Money(item.subTotal()))
                        .build())
                .toList();

        StreetAddress address = command.address() == null
                ? null
                : new StreetAddress(
                UUID.randomUUID(),
                command.address().street(),
                command.address().postalCode(),
                command.address().city()
        );

        return Order.builder()
                .customerId(new CustomerId(command.customerId()))
                .businessId(new BusinessId(command.businessId()))
                .deliveryAddress(address)
                .price(new Money(command.price()))
                .items(items)
                .build();
    }
}
