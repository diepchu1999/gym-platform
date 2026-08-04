package com.gym.finance.application.port.out;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Optional;

public interface WriteInstallmentPort {
    Optional<InsertedInstallment> insertDraft(NewInstallment installment);

    int submit(String applicationCode, OffsetDateTime submittedAt);

    int markPendingProviderApproval(String applicationCode);

    int approve(
            String applicationCode,
            String providerApplicationCode,
            OffsetDateTime approvedAt
    );

    int reject(String applicationCode, String reason);

    int disburse(String applicationCode);

    record NewInstallment(long orderId, String provider, BigDecimal amount) {
    }

    record InsertedInstallment(long id, String code) {
    }
}
