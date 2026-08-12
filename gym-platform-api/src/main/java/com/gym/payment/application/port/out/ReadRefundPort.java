package com.gym.payment.application.port.out;

import com.gym.payment.api.ManualRefundRef;
import com.gym.payment.domain.PaymentMethod;
import com.gym.shared.api.PageResponse;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

public interface ReadRefundPort {
    Optional<ManualRefundRef> findByCode(String refundCode);

    Optional<ManualRefundRef> findBySourceInterruption(String interruptionCode);

    PageResponse<ManualRefundRef> findPage(
            long branchId,
            String status,
            int pageIndex,
            int size
    );

    List<AvailablePayment> lockAvailablePayments(long orderId);

    record AvailablePayment(
            long id,
            String code,
            PaymentMethod method,
            BigDecimal amount,
            BigDecimal allocatedAmount,
            String currency,
            OffsetDateTime paidAt
    ) {
        public BigDecimal availableAmount() {
            return amount.subtract(allocatedAmount);
        }
    }
}
