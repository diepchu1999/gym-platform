package com.gym.inventory.application.port.out;

import com.gym.inventory.domain.FefoBatchAllocator;

import java.time.LocalDate;
import java.util.Optional;

public interface WriteProductBatchPort {
    Optional<MutatedBatch> receivePurchaseOrderBatch(PurchaseOrderBatchReceipt receipt);

    Optional<MutatedBatch> deductTransferBatch(TransferBatchDeduction deduction);

    Optional<MutatedBatch> deductSaleBatch(SaleBatchDeduction deduction);

    Optional<MutatedBatch> receiveTransferredBatch(TransferBatchReceipt receipt);

    Optional<MutatedBatch> restoreTransferBatch(TransferBatchRestoration restoration);

    Optional<MutatedBatch> adjustBatch(BatchAdjustment adjustment);

    record PurchaseOrderBatchReceipt(
            long productId,
            long branchId,
            String batchNo,
            LocalDate expiryDate,
            int quantity
    ) {
    }

    record TransferBatchDeduction(
            long transferId,
            FefoBatchAllocator.Allocation allocation
    ) {
    }

    record SaleBatchDeduction(FefoBatchAllocator.Allocation allocation) {
    }

    record TransferBatchReceipt(
            long productId,
            long branchId,
            String batchNo,
            LocalDate expiryDate,
            int quantity
    ) {
    }

    record TransferBatchRestoration(long sourceBatchId, int quantity) {
    }

    record BatchAdjustment(
            long productId,
            long branchId,
            String batchNo,
            LocalDate expiryDate,
            int quantityDelta
    ) {
    }

    record MutatedBatch(long id, int quantityAfter) {
    }
}
