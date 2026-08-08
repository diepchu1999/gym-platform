package com.gym.inventory.adapter.in.rest.admin.request;

import java.math.BigDecimal;

public record CreateProductRequest(
        String branchCode,
        String name,
        String category,
        String productType,
        String partnerCode,
        BigDecimal price,
        String currency,
        Boolean trackBatch
) {
}
