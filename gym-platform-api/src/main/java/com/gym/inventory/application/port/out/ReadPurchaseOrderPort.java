package com.gym.inventory.application.port.out;

import com.gym.inventory.domain.PurchaseOrderStatus;
import com.gym.shared.api.PageResponse;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

public interface ReadPurchaseOrderPort {
    Optional<PurchaseOrderSource> findPurchaseOrderByCode(String code);

    List<PurchaseOrderItemSource> listItems(long purchaseOrderId);

    PageResponse<PurchaseOrderListSource> search(SearchCriteria criteria);

    record SearchCriteria(
            long branchId,
            String keyword,
            PurchaseOrderStatus status,
            String partnerCode,
            int pageIndex,
            int size
    ) {
    }

    record PurchaseOrderSource(
            long id,
            String code,
            long partnerId,
            String partnerCode,
            String partnerName,
            long branchId,
            PurchaseOrderStatus status,
            BigDecimal totalAmount,
            OffsetDateTime createdAt,
            OffsetDateTime updatedAt
    ) {
    }

    record PurchaseOrderItemSource(
            long id,
            long purchaseOrderId,
            long productId,
            String productSku,
            String productName,
            boolean trackBatch,
            int quantity,
            BigDecimal unitCost,
            BigDecimal lineAmount
    ) {
    }

    record PurchaseOrderListSource(
            String code,
            String partnerCode,
            String partnerName,
            long branchId,
            PurchaseOrderStatus status,
            int itemCount,
            BigDecimal totalAmount,
            OffsetDateTime createdAt,
            OffsetDateTime updatedAt
    ) {
    }
}
