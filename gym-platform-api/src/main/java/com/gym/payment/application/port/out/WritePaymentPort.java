package com.gym.payment.application.port.out;

import com.gym.payment.domain.PaymentMethod;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Optional;

public interface WritePaymentPort {
    Optional<InsertedPayment> insertPending(NewPayment payment);

    int markPendingPaid(String paymentCode, OffsetDateTime paidAt);

    int markOnlinePendingPaid(
            String paymentCode,
            String provider,
            String providerTransactionId,
            OffsetDateTime paidAt
    );

    int markOnlinePendingFailed(
            String paymentCode,
            String provider,
            String providerTransactionId
    );

    int markOnlinePendingExpired(
            String paymentCode,
            String provider,
            String providerTransactionId
    );

    record NewPayment(
            long orderId,
            PaymentMethod method,
            String provider,
            String idempotencyKey,
            BigDecimal amount,
            String currency
    ) {
    }

    record InsertedPayment(long id, String code) {
    }
}
