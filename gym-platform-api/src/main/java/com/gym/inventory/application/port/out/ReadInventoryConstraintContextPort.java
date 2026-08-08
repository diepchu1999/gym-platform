package com.gym.inventory.application.port.out;

import java.util.Optional;

public interface ReadInventoryConstraintContextPort {
    Optional<ProductContext> findProductContext(long productId);

    Optional<TransferContext> findTransferContext(long transferId);

    record ProductContext(String sku) {
    }

    record TransferContext(
            String code,
            String productSku,
            long fromBranchId,
            long toBranchId
    ) {
    }
}
