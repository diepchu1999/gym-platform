package com.gym.inventory.api;

import java.math.BigDecimal;
import java.util.List;

public interface InventorySaleDirectory {
    InventorySaleQuote quote(
            long branchId,
            InventorySaleType saleType,
            List<RequestedItem> items
    );

    void validateSnapshot(
            long branchId,
            InventorySaleType saleType,
            String currency,
            List<SnapshotItem> items
    );

    record RequestedItem(String productSku, int quantity) {
    }

    record SnapshotItem(
            long productId,
            int quantity,
            BigDecimal unitPrice,
            BigDecimal lineAmount
    ) {
    }
}
