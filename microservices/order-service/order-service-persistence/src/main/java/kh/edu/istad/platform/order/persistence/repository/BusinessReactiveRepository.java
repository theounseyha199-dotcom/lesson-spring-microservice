package kh.edu.istad.platform.order.persistence.repository;

import kh.edu.istad.platform.order.persistence.entity.BusinessEntity;
import kh.edu.istad.platform.order.persistence.entity.BusinessEntityId;
import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.r2dbc.repository.R2dbcRepository;
import org.springframework.data.repository.query.Param;
import reactor.core.publisher.Flux;

import java.util.UUID;

public interface BusinessReactiveRepository extends R2dbcRepository<BusinessEntity, BusinessEntityId> {
    Flux<BusinessEntity> findAllByBusinessActive(Boolean businessActive);

    @Query("SELECT business_id, product_id, business_active, product_name, product_price FROM businesses WHERE business_id = :businessId")
    Flux<BusinessEntity> findAllByBusinessId(@Param("businessId") UUID businessId);
}
