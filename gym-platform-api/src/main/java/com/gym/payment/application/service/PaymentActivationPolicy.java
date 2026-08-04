package com.gym.payment.application.service;

import com.gym.contract.api.ContractRef;
import com.gym.shared.error.DomainException;

final class PaymentActivationPolicy {
    private PaymentActivationPolicy() {
    }

    static void requireSignedPendingContract(ContractRef contract) {
        if (!"PENDING_SIGNATURE".equals(contract.status()) || contract.signedAt() == null) {
            throw DomainException.validation("Contract must be signed before recording payment");
        }
    }
}
