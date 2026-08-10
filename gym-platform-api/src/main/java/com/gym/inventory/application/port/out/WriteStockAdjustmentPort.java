package com.gym.inventory.application.port.out;

import java.util.Optional;

public interface WriteStockAdjustmentPort {
    Optional<InsertedAdjustment> recordAdjustment(NewAdjustment adjustment);

    record NewAdjustment(
            long productId,
            long branchId,
            Long productBatchId,
            int quantityDelta,
            String reason,
            long createdBy
    ) {
    }

    record InsertedAdjustment(
            long id,
            String code,
            int quantityAfter
    ) {
    }
}
