package kh.edu.istad.platform.order.domain;

import kh.edu.istad.common.domain.valueobject.BusinessId;
import kh.edu.istad.common.domain.valueobject.CustomerId;
import kh.edu.istad.common.domain.valueobject.Money;
import kh.edu.istad.common.domain.valueobject.OrderId;
import kh.edu.istad.common.domain.valueobject.OrderStatus;
import kh.edu.istad.common.domain.valueobject.ProductId;
import kh.edu.istad.platform.order.domain.entity.Business;
import kh.edu.istad.platform.order.domain.entity.Customer;
import kh.edu.istad.platform.order.domain.entity.Order;
import kh.edu.istad.platform.order.domain.entity.OrderItem;
import kh.edu.istad.platform.order.domain.entity.Product;
import kh.edu.istad.platform.order.domain.exception.OrderDomainException;
import kh.edu.istad.platform.order.domain.service.OrderDomainService;
import kh.edu.istad.platform.order.domain.service.OrderDomainServiceImpl;
import kh.edu.istad.platform.order.domain.valueobject.OrderItemId;
import kh.edu.istad.platform.order.domain.valueobject.StreetAddress;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class OrderTest {
    private final OrderDomainService orderDomainService = new OrderDomainServiceImpl();

    private OrderItem item(UUID productId, int quantity, String price) {
        Money unitPrice = new Money(new BigDecimal(price));
        return OrderItem.builder()
                .product(Product.builder().id(new ProductId(productId)).price(unitPrice).build())
                .quantity(quantity)
                .price(unitPrice)
                .subTotal(unitPrice.multiply(quantity))
                .build();
    }

    @Test
    void approvesAndCancelsOnlyFromAllowedStates() {
        var id = UUID.randomUUID();
        var orderItem = item(UUID.randomUUID(), 1, "3.25");
        var approved = Order.builder()
                .id(new OrderId(id))
                .customerId(new CustomerId(id))
                .businessId(new BusinessId(id))
                .deliveryAddress(new StreetAddress(UUID.randomUUID(), "Phnom Penh", "12000", "Phnom Penh"))
                .price(orderItem.getSubTotal())
                .items(List.of(orderItem))
                .orderStatus(OrderStatus.PAID)
                .createdAt(Instant.now())
                .build();
        approved.approve();
        assertEquals(OrderStatus.APPROVED, approved.getOrderStatus());
        assertThrows(OrderDomainException.class, approved::cancel);

        var cancelling = Order.builder()
                .id(new OrderId(id))
                .customerId(new CustomerId(id))
                .businessId(new BusinessId(id))
                .deliveryAddress(new StreetAddress(UUID.randomUUID(), "Phnom Penh", "12000", "Phnom Penh"))
                .price(orderItem.getSubTotal())
                .items(List.of(orderItem))
                .orderStatus(OrderStatus.PAID)
                .createdAt(Instant.now())
                .build();
        cancelling.initCancel(List.of("Payment reversal requested"));
        assertEquals(OrderStatus.CANCELLING, cancelling.getOrderStatus());
        assertEquals(List.of("Payment reversal requested"), cancelling.getFailureMessages());
        cancelling.cancel();
        assertEquals(OrderStatus.CANCELLED, cancelling.getOrderStatus());
    }

    @Test
    void rejectsAChangedProductPrice() {
        var id = UUID.randomUUID();
        var orderItem = item(UUID.randomUUID(), 1, "3.25");
        var order = Order.builder()
                .id(new OrderId(id))
                .customerId(new CustomerId(id))
                .businessId(new BusinessId(id))
                .deliveryAddress(new StreetAddress(UUID.randomUUID(), "Phnom Penh", "12000", "Phnom Penh"))
                .price(orderItem.getSubTotal())
                .items(List.of(orderItem))
                .orderStatus(OrderStatus.PENDING)
                .createdAt(Instant.now())
                .build();
        orderItem.getProduct().updateConfirmedNameAndPrice("Item", new Money(new BigDecimal("4.00")));

        assertThrows(OrderDomainException.class, order::validateOrder);
    }

    @Test
    void initializesAndValidatesOrderViaDomainService() {
        var id = UUID.randomUUID();
        var productId = UUID.randomUUID();
        var business = Business.builder()
                .id(new BusinessId(id))
                .active(true)
                .products(List.of(Product.builder()
                        .id(new ProductId(productId))
                        .name("Item")
                        .price(new Money(new BigDecimal("3.25")))
                        .build()))
                .build();
        var orderItem = item(productId, 1, "3.25");
        var order = Order.builder()
                .customerId(new CustomerId(id))
                .businessId(business.getId())
                .deliveryAddress(new StreetAddress(UUID.randomUUID(), "Phnom Penh", "12000", "Phnom Penh"))
                .price(new Money(new BigDecimal("3.25")))
                .items(List.of(orderItem))
                .createdAt(Instant.now())
                .build();

        var event = orderDomainService.validateAndInitiateOrder(order, business);

        assertNotNull(event);
        assertNotNull(event.createdAt());
        assertDoesNotThrow(order::validateOrder);
        assertNotNull(order.getId());
        assertNotNull(order.getTrackingId().value());
        assertEquals(OrderStatus.PENDING, order.getOrderStatus());
        assertEquals(new OrderItemId(1), orderItem.getId());
        assertEquals(order.getId(), orderItem.getOrderId());
        assertEquals("Item", orderItem.getProduct().getName());
        order.pay();
        assertEquals(OrderStatus.PAID, order.getOrderStatus());
        assertThrows(OrderDomainException.class, order::pay);
    }

    @Test
    void rejectsInactiveBusinessAndEmptyItems() {
        var id = UUID.randomUUID();
        var productId = UUID.randomUUID();
        var inactiveBusiness = Business.builder()
                .id(new BusinessId(id))
                .active(false)
                .products(List.of())
                .build();
        var orderItem = item(productId, 2, "3.25");
        var order = Order.builder()
                .customerId(new CustomerId(id))
                .businessId(inactiveBusiness.getId())
                .deliveryAddress(new StreetAddress(UUID.randomUUID(), "Phnom Penh", "12000", "Phnom Penh"))
                .price(new Money(new BigDecimal("6.50")))
                .items(List.of(orderItem))
                .build();

        assertThrows(OrderDomainException.class,
                () -> orderDomainService.validateAndInitiateOrder(order, inactiveBusiness));

        var emptyOrder = Order.builder()
                .customerId(new CustomerId(id))
                .businessId(new BusinessId(id))
                .price(new Money(new BigDecimal("6.50")))
                .items(List.of())
                .build();
        assertThrows(OrderDomainException.class, emptyOrder::validateOrder);
    }

    @Test
    void buildsCustomerWithTypedId() {
        var id = UUID.randomUUID();
        var customer = Customer.Builder.builder()
                .id(new CustomerId(id))
                .userName("customer")
                .build();

        assertEquals(new CustomerId(id), customer.getId());
        assertEquals("customer", customer.getUserName());
    }
}
