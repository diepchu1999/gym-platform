package com.gym.inventory.application.port.out;

import com.gym.inventory.domain.FefoBatchAllocator;
import com.gym.shared.api.PageResponse;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

public interface ReadProductBatchPort {
    Optional<ProductBatchSource> findByNaturalKey(
            long productId,
            long branchId,
            String batchNo
    );

    List<FefoBatchAllocator.AvailableBatch> lockIssuableFefo(
            long productId,
            long branchId,
            LocalDate transactionDate
    );

    PageResponse<ProductBatchSource> search(SearchCriteria criteria);

    record SearchCriteria(
            long branchId,
            String productSku,
            Boolean expired,
            LocalDate transactionDate,
            int pageIndex,
            int size
    ) {
    }

    record ProductBatchSource(
            long id,
            long productId,
            String productSku,
            String productName,
            long branchId,
            String batchNo,
            LocalDate expiryDate,
            int quantity,
            OffsetDateTime createdAt,
            OffsetDateTime updatedAt
    ) {
    }
}
