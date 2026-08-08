package com.gym.inventory.application.view;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record ProductDetail(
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
}
