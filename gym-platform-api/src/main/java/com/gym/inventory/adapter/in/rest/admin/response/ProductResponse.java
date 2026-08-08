package com.gym.inventory.adapter.in.rest.admin.response;

import com.gym.inventory.application.view.ProductDetail;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record ProductResponse(
        String sku,
        String name,
        String category,
        String productType,
        String partnerCode,
        String partnerName,
        BigDecimal price,
        String currency,
        boolean trackBatch,
        boolean active,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
    public static ProductResponse fromDomain(ProductDetail detail) {
        return new ProductResponse(
                detail.sku(),
                detail.name(),
                detail.category(),
                detail.productType(),
                detail.partnerCode(),
                detail.partnerName(),
                detail.price(),
                detail.currency(),
                detail.trackBatch(),
                detail.active(),
                detail.createdAt(),
                detail.updatedAt()
        );
    }
}
