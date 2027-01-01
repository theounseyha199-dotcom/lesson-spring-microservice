package kh.edu.istad.platform.order.domain.service;

import kh.edu.istad.common.domain.valueobject.ProductId;
import kh.edu.istad.platform.order.domain.entity.Business;
import kh.edu.istad.platform.order.domain.entity.Order;
import kh.edu.istad.platform.order.domain.entity.OrderItem;
import kh.edu.istad.platform.order.domain.entity.Product;
import kh.edu.istad.platform.order.domain.event.OrderCreatedEvent;
import kh.edu.istad.platform.order.domain.exception.OrderDomainException;

import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

public class OrderDomainServiceImpl implements OrderDomainService {

    private static final String UTC = "UTC";

    @Override
    public OrderCreatedEvent validateAndInitiateOrder(Order order, Business business) {
        validateBusiness(business);
        setOrderProductInformation(order, business);
        order.initializeOrder();
        return new OrderCreatedEvent(order, ZonedDateTime.now(ZoneId.of(UTC)));
    }

    private void validateBusiness(Business business) {
        if (business == null || !Boolean.TRUE.equals(business.getActive())) {
            throw new OrderDomainException("Business with id "
                    + (business != null ? business.getId() : null)
                    + " is currently not active");
        }
    }

    private void setOrderProductInformation(Order order, Business business) {
        Map<ProductId, Product> businessProducts = business.getProducts() == null
                ? Map.of()
                : business.getProducts().stream()
                .collect(Collectors.toMap(Product::getId, Function.identity(), (first, ignored) -> first));

        if (order.getItems() == null) {
            return;
        }

        for (OrderItem orderItem : order.getItems()) {
            Product currentProduct = orderItem.getProduct();
            if (currentProduct == null || currentProduct.getId() == null) {
                throw new OrderDomainException("Order item product is required");
            }
            Product businessProduct = businessProducts.get(currentProduct.getId());
            if (businessProduct == null) {
                throw new OrderDomainException("Product with id " + currentProduct.getId()
                        + " is not available in business " + business.getId());
            }
            currentProduct.updateConfirmedNameAndPrice(businessProduct.getName(), businessProduct.getPrice());
        }
    }
}
