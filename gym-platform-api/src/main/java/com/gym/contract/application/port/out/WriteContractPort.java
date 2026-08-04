package com.gym.contract.application.port.out;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public interface WriteContractPort {
    InsertedContract insert(NewContract contract);

    int moveDraftToPendingSignature(String code);

    int signPendingContract(String code, OffsetDateTime signedAt);

    int activateSignedPendingContract(
            String code,
            OffsetDateTime effectiveFrom,
            OffsetDateTime effectiveTo
    );

    record NewContract(
            long memberId,
            long packagePlanId,
            long saleBranchId,
            BigDecimal totalAmount,
            String currency
    ) {
    }

    record InsertedContract(long id, String code) {
    }
}
