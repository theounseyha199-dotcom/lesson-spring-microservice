package kh.edu.istad.platform.order.persistence.adapter;

import kh.edu.istad.common.domain.valueobject.CustomerId;
import kh.edu.istad.platform.order.domain.entity.Customer;
import kh.edu.istad.platform.order.domain.port.out.repository.CustomerRepository;
import kh.edu.istad.platform.order.persistence.repository.CustomerReactiveRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.util.UUID;

@Component
@Slf4j
@RequiredArgsConstructor
public class CustomerRepositoryAdapter implements CustomerRepository {

    private final CustomerReactiveRepository customerReactiveRepository;

    @Override
    public Mono<Customer> findCustomer(UUID customerId) {
        return customerReactiveRepository.findById(customerId)
                .map(entity -> Customer.Builder.builder()
                        .id(new CustomerId(entity.getId()))
                        .userName(entity.getUsername())
                        .familyName(entity.getFamilyName())
                        .givenName(entity.getGivenName())
                        .build());
    }
}
