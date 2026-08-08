package com.gym.inventory.api;

import java.math.BigDecimal;
import java.util.List;

public record InventorySaleQuote(
        String currency,
        BigDecimal totalAmount,
        List<Item> items
) {
    public InventorySaleQuote {
        items = List.copyOf(items);
    }

    public record Item(
            long productId,
            String productSku,
            String productName,
            int quantity,
            BigDecimal unitPrice,
            BigDecimal lineAmount
    ) {
    }
}
