package com.gym.finance.domain;

import com.gym.shared.error.DomainException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InstallmentPaymentPolicyTests {
    @Test
    void onlyDisbursedIsPaymentEffective() {
        for (InstallmentStatus status : InstallmentStatus.values()) {
            if (status == InstallmentStatus.DISBURSED) {
                assertTrue(InstallmentPaymentPolicy.isPaymentEffective(status));
            } else {
                assertFalse(InstallmentPaymentPolicy.isPaymentEffective(status));
            }
        }
    }

    @Test
    void approvedMustNotActivatePayment() {
        assertThrows(
                DomainException.class,
                () -> InstallmentPaymentPolicy.requirePaymentEffective(
                        InstallmentStatus.APPROVED
                )
        );
    }
}
