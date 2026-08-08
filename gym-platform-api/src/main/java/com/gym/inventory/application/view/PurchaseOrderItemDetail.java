package com.gym.inventory.application.view;

import java.math.BigDecimal;

public record PurchaseOrderItemDetail(
        String productSku,
        String productName,
        boolean trackBatch,
        int quantity,
        BigDecimal unitCost,
        BigDecimal lineAmount
) {
}
