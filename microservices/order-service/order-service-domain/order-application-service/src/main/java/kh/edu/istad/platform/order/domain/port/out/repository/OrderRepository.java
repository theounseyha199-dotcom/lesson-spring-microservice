package kh.edu.istad.platform.order.domain.port.out.repository;

import kh.edu.istad.platform.order.domain.entity.Order;
import reactor.core.publisher.Mono;

public interface OrderRepository {

    Mono<Order> saveOrder(Order order);
}
