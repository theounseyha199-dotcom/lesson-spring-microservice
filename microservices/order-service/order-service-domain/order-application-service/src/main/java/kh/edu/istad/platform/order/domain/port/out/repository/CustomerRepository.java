package kh.edu.istad.platform.order.domain.port.out.repository;

import kh.edu.istad.platform.order.domain.entity.Customer;
import reactor.core.publisher.Mono;

import java.util.UUID;

public interface CustomerRepository {
    Mono<Customer> findCustomer(UUID customerId);
}
