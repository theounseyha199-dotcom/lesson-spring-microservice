package kh.edu.istad.platform.business.persistence;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import org.springframework.data.mongodb.core.mapping.FieldType;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Document("products")
public record ProductDocument(
        @Id String id,
        String businessId,
        String sku,
        String name,
        String category,
        @Field(targetType = FieldType.DECIMAL128) BigDecimal price,
        String currency,
        String badge,
        String accent,
        String description,
        List<String> highlights,
        int stock,
        boolean active,
        Instant createdAt
) {}
