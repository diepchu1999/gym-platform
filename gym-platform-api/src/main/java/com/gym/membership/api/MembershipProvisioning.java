package com.gym.membership.api;

import java.time.OffsetDateTime;

public interface MembershipProvisioning {
    TrialMembershipRef createTrial(
            long memberId,
            String saleBranchCode,
            OffsetDateTime effectiveFrom,
            OffsetDateTime effectiveTo
    );
}
