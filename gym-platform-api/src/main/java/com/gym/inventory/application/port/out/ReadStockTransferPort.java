package com.gym.inventory.application.port.out;

import com.gym.inventory.domain.StockTransferStatus;
import com.gym.shared.api.PageResponse;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

public interface ReadStockTransferPort {
    Optional<StockTransferSource> findTransferByCode(String code);

    List<StockTransferBatchSource> listBatches(long transferId);

    PageResponse<StockTransferSource> search(SearchCriteria criteria);

    record SearchCriteria(
            long branchId,
            String productSku,
            StockTransferStatus status,
            int pageIndex,
            int size
    ) {
    }

    record StockTransferSource(
            long id,
            String code,
            long productId,
            String productSku,
            String productName,
            boolean trackBatch,
            long fromBranchId,
            long toBranchId,
            int quantity,
            StockTransferStatus status,
            long createdBy,
            OffsetDateTime createdAt,
            OffsetDateTime dispatchedAt,
            OffsetDateTime completedAt,
            OffsetDateTime cancelledAt
    ) {
    }

    record StockTransferBatchSource(
            long sourceBatchId,
            String batchNo,
            LocalDate expiryDate,
            int quantity
    ) {
    }
}
