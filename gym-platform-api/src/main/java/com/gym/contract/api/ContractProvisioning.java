package com.gym.contract.api;

import java.math.BigDecimal;

public interface ContractProvisioning {
    ContractRef createPendingSignatureForPackagePurchase(
            long memberId,
            long packagePlanId,
            long saleBranchId,
            BigDecimal totalAmount,
            String currency
    );
}
