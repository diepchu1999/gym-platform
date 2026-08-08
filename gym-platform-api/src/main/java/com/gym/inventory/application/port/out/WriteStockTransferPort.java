package com.gym.inventory.application.port.out;

import com.gym.inventory.domain.StockTransferStatus;

import java.util.Optional;

public interface WriteStockTransferPort {
    InsertedTransfer create(NewTransfer transfer);

    int claimDispatch(String code);

    Optional<ChangedStock> recordTransferOut(TransferStockChange change);

    int claimCompletion(String code);

    ChangedStock recordTransferIn(TransferStockChange change);

    Optional<CancellationClaim> claimCancellation(String code);

    ChangedStock recordReturn(TransferStockChange change);

    record NewTransfer(
            long productId,
            long fromBranchId,
            long toBranchId,
            int quantity,
            long createdBy
    ) {
    }

    record TransferStockChange(
            long transferId,
            long productId,
            long branchId,
            int quantity,
            long actorStaffId
    ) {
    }

    record InsertedTransfer(long id, String code) {
    }

    record ChangedStock(int quantityAfter) {
    }

    record CancellationClaim(long transferId, StockTransferStatus previousStatus) {
    }
}
