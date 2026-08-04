package com.gym.membership.api;

import java.time.OffsetDateTime;

public interface MembershipProvisioning {
    ActivatedMembershipRef activatePaidContract(
            long memberId,
            long packagePlanId,
            long contractId,
            String contractCode,
            long saleBranchId,
            OffsetDateTime effectiveFrom,
            OffsetDateTime effectiveTo
    );

    TrialMembershipRef createTrial(
            long memberId,
            String saleBranchCode,
            OffsetDateTime effectiveFrom,
            OffsetDateTime effectiveTo
    );
}
