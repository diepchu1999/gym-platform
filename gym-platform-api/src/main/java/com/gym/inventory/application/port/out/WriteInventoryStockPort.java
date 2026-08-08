package com.gym.inventory.application.port.out;

import java.util.Optional;

public interface WriteInventoryStockPort {
    ReceivedStock receivePurchaseOrderItem(PurchaseOrderReceipt receipt);

    Optional<SoldStock> recordSale(SaleStockChange sale);

    record PurchaseOrderReceipt(
            long purchaseOrderItemId,
            long productId,
            long branchId,
            int quantity,
            long receivedByStaffId
    ) {
    }

    record ReceivedStock(int quantityAfterReceipt) {
    }

    record SaleStockChange(
            long orderItemId,
            String orderCode,
            long productId,
            long branchId,
            int quantity,
            long soldByStaffId
    ) {
    }

    record SoldStock(int quantityAfterSale) {
    }
}
