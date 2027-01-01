package kh.edu.istad.platform.order.domain.command;


import kh.edu.istad.platform.order.domain.entity.Order;
import kh.edu.istad.platform.order.domain.event.OrderCreatedEvent;
import kh.edu.istad.platform.order.domain.mapper.OrderDomainMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

@Component
@Slf4j
@RequiredArgsConstructor
public class CreateOrderCommandHandler {

    private final CreateOrderHelper createOrderHelper;
    private final OrderDomainMapper orderDomainMapper;

    public Mono<CreateOrderResult> handle(CreateOrderCommand command) {
        log.info("Received CreateOrderCommand {}", command);
        return createOrderHelper
                .persistOrder(command)
                //publish the envent to kafka
                .flatMap(this::publishOrderCreatedEvent)
                .map(orderDomainMapper::toResult);
    }

    private Mono<Order> publishOrderCreatedEvent(OrderCreatedEvent orderCreatedEvent) {
        log.info("Order created event ready for order id: {}", orderCreatedEvent.order().getId());
        return Mono.just(orderCreatedEvent.order());
    }
}