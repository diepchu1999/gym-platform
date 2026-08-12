package com.gym.massage.api;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Optional;

public interface MassageApprovedRecovery {
    RestorationResult restoreQuota(
            long bookingId,
            String interruptionCode,
            OffsetDateTime restoredAt
    );

    Optional<RefundQuote> findRefundQuote(long bookingId);

    record RestorationResult(boolean restored, boolean alreadyRestored) {
    }

    record RefundQuote(long orderId, BigDecimal amount, String currency) {
    }
}
