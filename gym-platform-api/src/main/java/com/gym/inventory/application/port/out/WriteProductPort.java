package com.gym.inventory.application.port.out;

import com.gym.inventory.domain.ProductType;

import java.math.BigDecimal;

public interface WriteProductPort {
    InsertedProduct createProduct(NewProduct product);

    record NewProduct(
            String name,
            String category,
            ProductType productType,
            Long partnerId,
            BigDecimal price,
            String currency,
            boolean trackBatch
    ) {
    }

    record InsertedProduct(long id, String sku) {
    }
}
