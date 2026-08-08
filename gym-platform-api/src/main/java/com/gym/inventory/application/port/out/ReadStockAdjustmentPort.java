package com.gym.inventory.application.port.out;

import com.gym.shared.api.PageResponse;

import java.time.OffsetDateTime;
import java.util.Optional;

public interface ReadStockAdjustmentPort {
    Optional<StockAdjustmentSource> findAdjustmentByCode(String code);

    PageResponse<StockAdjustmentSource> search(SearchCriteria criteria);

    record SearchCriteria(
            long branchId,
            String productSku,
            int pageIndex,
            int size
    ) {
    }

    record StockAdjustmentSource(
            long id,
            String code,
            long productId,
            String productSku,
            String productName,
            long branchId,
            String batchNo,
            int quantityDelta,
            String reason,
            long createdBy,
            OffsetDateTime createdAt
    ) {
    }
}
