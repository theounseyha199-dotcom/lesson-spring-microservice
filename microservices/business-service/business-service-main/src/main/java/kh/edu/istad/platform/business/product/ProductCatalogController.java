package kh.edu.istad.platform.business.product;

import kh.edu.istad.platform.business.persistence.ProductDocument;
import kh.edu.istad.platform.business.persistence.ProductMongoRepository;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/products")
public class ProductCatalogController {
    private final ProductMongoRepository repository;

    public ProductCatalogController(ProductMongoRepository repository) {
        this.repository = repository;
    }

    @GetMapping
    public Flux<ProductResponse> list(@RequestParam(name = "category", required = false) String category) {
        return repository.findByActiveTrue()
                .filter(p -> category == null || category.isBlank() || "All".equalsIgnoreCase(category)
                        || category.equalsIgnoreCase(p.category()))
                .map(ProductResponse::from);
    }

    @GetMapping("/{productId}")
    public Mono<ProductResponse> getById(@PathVariable("productId") String productId) {
        return repository.findById(productId)
                .switchIfEmpty(Mono.error(new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found")))
                .map(ProductResponse::from);
    }

    public record ProductResponse(
            String productId,
            String businessId,
            String sku,
            String name,
            String category,
            BigDecimal price,
            String currency,
            String badge,
            String accent,
            String description,
            List<String> highlights,
            int stock,
            boolean active,
            Instant createdAt
    ) {
        static ProductResponse from(ProductDocument doc) {
            return new ProductResponse(
                    doc.id(),
                    doc.businessId(),
                    doc.sku(),
                    doc.name(),
                    doc.category(),
                    doc.price(),
                    doc.currency(),
                    doc.badge(),
                    doc.accent(),
                    doc.description(),
                    doc.highlights() == null ? List.of() : doc.highlights(),
                    doc.stock(),
                    doc.active(),
                    doc.createdAt()
            );
        }
    }
}
