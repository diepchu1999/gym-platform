package com.gym.privateroom.api;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Optional;

public interface PrivateRoomApprovedRecovery {
    RestorationResult restoreQuota(long bookingId, OffsetDateTime restoredAt);

    Optional<RefundQuote> findRefundQuote(long bookingId);

    record RestorationResult(boolean restored, boolean alreadyRestored) {
    }

    record RefundQuote(long orderId, BigDecimal amount, String currency) {
    }
}
