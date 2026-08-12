package com.gym.payment.application.port.out;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

public interface WriteRefundPort {
    Optional<InsertedRefund> insertPending(NewRefund refund);

    void insertAllocations(long refundId, List<NewAllocation> allocations);

    SettlementSummary complete(
            String refundCode,
            long completedByStaffId,
            String completionNote,
            OffsetDateTime completedAt
    );

    record NewRefund(
            long orderId,
            long branchId,
            String sourceInterruptionCode,
            long approvedByStaffId,
            BigDecimal amount,
            String reason
    ) {
    }

    record NewAllocation(long paymentId, BigDecimal amount) {
    }

    record InsertedRefund(long id, String code) {
    }

    record SettlementSummary(int completedRefunds, int updatedPayments, int updatedOrders) {
        public boolean completed() {
            return completedRefunds == 1 && updatedPayments > 0 && updatedOrders == 1;
        }
    }
}
