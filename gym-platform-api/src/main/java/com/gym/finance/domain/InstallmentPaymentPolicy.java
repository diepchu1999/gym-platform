package com.gym.finance.domain;

import com.gym.shared.error.DomainException;

public final class InstallmentPaymentPolicy {
    private static final InstallmentStatus PAYMENT_EFFECTIVE_STATUS =
            InstallmentStatus.DISBURSED;

    private InstallmentPaymentPolicy() {
    }

    public static boolean isPaymentEffective(InstallmentStatus status) {
        return status == PAYMENT_EFFECTIVE_STATUS;
    }

    public static void requirePaymentEffective(InstallmentStatus status) {
        if (!isPaymentEffective(status)) {
            throw DomainException.validation(
                    "Installment activates the package only after DISBURSED"
            );
        }
    }
}
