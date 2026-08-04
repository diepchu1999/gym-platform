package com.gym.payment.api;

import java.time.OffsetDateTime;

public interface InstallmentPaymentProvisioning {
    InstallmentCandidateRef requireEligibleCandidate(long orderId);

    InstallmentActivationRef activateDisbursed(
            long orderId,
            String applicationCode,
            String provider,
            OffsetDateTime disbursedAt
    );
}
