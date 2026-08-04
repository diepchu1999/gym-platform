package com.gym.contract.api;

import java.time.OffsetDateTime;

public interface ContractActivation {
    ContractRef activateAfterPayment(
            long contractId,
            OffsetDateTime effectiveFrom,
            OffsetDateTime effectiveTo
    );
}
