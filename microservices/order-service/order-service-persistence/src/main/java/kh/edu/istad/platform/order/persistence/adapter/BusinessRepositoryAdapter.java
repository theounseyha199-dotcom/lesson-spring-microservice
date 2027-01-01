package kh.edu.istad.platform.order.persistence.adapter;

import kh.edu.istad.common.domain.valueobject.Money;
import kh.edu.istad.common.domain.valueobject.ProductId;
import kh.edu.istad.platform.order.domain.entity.Business;
import kh.edu.istad.platform.order.domain.entity.Product;
import kh.edu.istad.platform.order.domain.port.out.repository.BusinessRepository;
import kh.edu.istad.platform.order.persistence.repository.BusinessReactiveRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Component
@Slf4j
@RequiredArgsConstructor
public class BusinessRepositoryAdapter implements BusinessRepository {

    private final BusinessReactiveRepository businessReactiveRepository;

    @Override
    public Mono<Business> findBusiness(Business business) {
        if (business == null || business.getId() == null) {
            return Mono.empty();
        }
        Set<UUID> requestedProductIds = business.getProducts() == null
                ? Set.of()
                : business.getProducts().stream()
                .filter(product -> product != null && product.getId() != null)
                .map(product -> product.getId().id())
                .collect(Collectors.toSet());

        return businessReactiveRepository.findAllByBusinessId(business.getId().value())
                .filter(entity -> requestedProductIds.isEmpty()
                        || (entity.getBusinessEntityId() != null
                        && requestedProductIds.contains(entity.getBusinessEntityId().productId())))
                .collectList()
                .filter(rows -> !rows.isEmpty())
                .map(rows -> Business.builder()
                        .id(business.getId())
                        .active(rows.getFirst().getBusinessActive())
                        .products(rows.stream()
                                .map(row -> Product.builder()
                                        .id(new ProductId(row.getBusinessEntityId().productId()))
                                        .name(row.getProductName())
                                        .price(new Money(row.getProductPrice()))
                                        .build())
                                .toList())
                        .build());
    }
}
