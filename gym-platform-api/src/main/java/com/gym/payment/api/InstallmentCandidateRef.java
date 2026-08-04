package com.gym.payment.api;

public record InstallmentCandidateRef(
        long orderId,
        String orderCode,
        String packagePlanCode,
        String packageType
) {
}
