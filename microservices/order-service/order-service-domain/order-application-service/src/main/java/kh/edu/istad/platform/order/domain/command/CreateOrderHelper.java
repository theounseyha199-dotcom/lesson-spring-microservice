package kh.edu.istad.platform.order.domain.command;

import kh.edu.istad.platform.order.domain.entity.Business;
import kh.edu.istad.platform.order.domain.entity.Customer;
import kh.edu.istad.platform.order.domain.entity.Order;
import kh.edu.istad.platform.order.domain.event.OrderCreatedEvent;
import kh.edu.istad.platform.order.domain.exception.OrderDomainException;
import kh.edu.istad.platform.order.domain.mapper.OrderDomainMapper;
import kh.edu.istad.platform.order.domain.port.out.repository.BusinessRepository;
import kh.edu.istad.platform.order.domain.port.out.repository.CustomerRepository;
import kh.edu.istad.platform.order.domain.port.out.repository.OrderRepository;
import kh.edu.istad.platform.order.domain.service.OrderDomainService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Mono;

import java.util.UUID;

@Component
@RequiredArgsConstructor
@Slf4j
public class CreateOrderHelper {

    private final CustomerRepository customerRepository;
    private final BusinessRepository businessRepository;
    private final OrderRepository orderRepository;
    private final OrderDomainMapper orderDomainMapper;
    private final OrderDomainService orderDomainService;

    @Transactional
    public Mono<OrderCreatedEvent> persistOrder(CreateOrderCommand createOrderCommand) {
        // 1. Validate customer (check in database)
        // 2. Validate business with product
        // 3. Process order domain logic
        // 4. Persist order into database
        return checkCustomer(createOrderCommand.customerId())
                .flatMap(customer -> checkBusiness(createOrderCommand))
                .flatMap(business -> {
                    Order order = orderDomainMapper.toDomain(createOrderCommand);
                    OrderCreatedEvent event = orderDomainService.validateAndInitiateOrder(order, business);
                    return orderRepository.saveOrder(event.order())
                            .map(savedOrder -> new OrderCreatedEvent(savedOrder, event.createdAt()));
                });
    }

    private Mono<Customer> checkCustomer(UUID customerId) {
        return customerRepository.findCustomer(customerId)
                .switchIfEmpty(Mono.error(new OrderDomainException("Customer has not found")));
    }

    private Mono<Business> checkBusiness(CreateOrderCommand createOrderCommand) {
        return businessRepository.findBusiness(orderDomainMapper.toBusiness(createOrderCommand))
                .switchIfEmpty(Mono.error(new OrderDomainException("Business has not found")));
    }
}
