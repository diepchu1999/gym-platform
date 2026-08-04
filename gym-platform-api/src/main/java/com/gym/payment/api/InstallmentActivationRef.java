package com.gym.payment.api;

public record InstallmentActivationRef(
        String paymentCode,
        String paymentStatus
) {
}
