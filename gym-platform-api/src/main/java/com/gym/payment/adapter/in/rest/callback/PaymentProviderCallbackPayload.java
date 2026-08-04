package com.gym.payment.adapter.in.rest.callback;

import java.math.BigDecimal;

public record PaymentProviderCallbackPayload(
        String providerTransactionId,
        String paymentCode,
        String status,
        BigDecimal amount,
        String currency
) {
}
