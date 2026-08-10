package com.gym.payment.application.port.out;

import com.gym.payment.domain.Payment;
import com.gym.payment.domain.PaymentMethod;
import com.gym.payment.domain.PaymentStatus;
import com.gym.payment.domain.OrderType;
import com.gym.shared.api.PageResponse;

import java.util.Optional;

public interface ReadPaymentPort {
    Optional<PaymentSource> findByCode(String code);

    Optional<PaymentSource> findById(long id);

    Optional<PaymentSource> findByIdempotencyKey(String idempotencyKey);

    Optional<PaymentSource> findLiveByOrderId(long orderId);

    Optional<PaymentSource> findByProviderTransaction(
            String provider,
            String providerTransactionId
    );

    PageResponse<PaymentSource> search(SearchCriteria criteria);

    record PaymentSource(
            Payment payment,
            String orderCode,
            OrderType orderType,
            long branchId,
            Long contractId
    ) {
    }

    record SearchCriteria(
            long branchId,
            PaymentStatus status,
            PaymentMethod paymentMethod,
            int pageIndex,
            int size
    ) {
    }
}
