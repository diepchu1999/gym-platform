package com.gym.payment.api;

import java.util.Optional;

public interface PaymentOrderDirectory {
    Optional<PaymentOrderRef> findRefByCode(String orderCode);

    Optional<PaymentOrderRef> findRefById(long orderId);
}
