package com.gym.inventory.application.port.out;

import java.math.BigDecimal;
import java.util.List;

public interface WritePurchaseOrderPort {
    InsertedPurchaseOrder createPurchaseOrder(NewPurchaseOrder purchaseOrder);

    int markOrdered(String code);

    int claimReceipt(String code);

    record NewPurchaseOrder(
            long partnerId,
            long branchId,
            BigDecimal totalAmount,
            List<NewPurchaseOrderItem> items
    ) {
    }

    record NewPurchaseOrderItem(
            long productId,
            int quantity,
            BigDecimal unitCost,
            BigDecimal lineAmount
    ) {
    }

    record InsertedPurchaseOrder(long id, String code) {
    }
}
