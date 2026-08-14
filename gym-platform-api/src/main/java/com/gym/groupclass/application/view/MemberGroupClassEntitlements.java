package com.gym.groupclass.application.view;

import com.gym.groupclass.api.MemberClassPassEntitlementRef;

import java.time.OffsetDateTime;
import java.util.List;

public record MemberGroupClassEntitlements(
        String memberCode,
        OffsetDateTime asOf,
        List<MemberClassPassEntitlementRef> classPasses,
        TrialEntitlement trial
) {
    public record TrialEntitlement(String status, int remainingSessions) {
    }
}
