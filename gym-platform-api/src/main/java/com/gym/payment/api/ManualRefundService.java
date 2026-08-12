package com.gym.payment.api;

import com.gym.shared.api.PageResponse;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Optional;

public interface ManualRefundService {
    ManualRefundRef createPending(CreateManualRefund request);

    SettlementResult complete(
            String refundCode,
            long completedByStaffId,
            String completionNote,
            OffsetDateTime completedAt
    );

    Optional<ManualRefundRef> findByCode(String refundCode);

    Optional<ManualRefundRef> findBySourceInterruption(String interruptionCode);

    PageResponse<ManualRefundRef> findPage(
            long branchId,
            String status,
            int page,
            int size
    );

    record CreateManualRefund(
            long orderId,
            long branchId,
            String sourceInterruptionCode,
            long approvedByStaffId,
            BigDecimal amount,
            String currency,
            String reason
    ) {
    }

    record SettlementResult(ManualRefundRef refund, boolean completedNow) {
    }
}
