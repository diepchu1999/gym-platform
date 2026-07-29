package com.gym.checkin.domain;

public final class CheckinAccessPolicy {
    private static final String ACTIVE_MEMBER_STATUS = "ACTIVE";

    public CheckinDecision evaluate(
            boolean branchActive,
            String memberStatus,
            CheckinMembershipAccess membership,
            boolean kycApproved
    ) {
        if (!branchActive) {
            return CheckinDecision.denied(CheckinDeniedReason.BRANCH_UNAVAILABLE, defaultType(membership), membershipId(membership));
        }
        if (!ACTIVE_MEMBER_STATUS.equals(memberStatus)) {
            return CheckinDecision.denied(CheckinDeniedReason.MEMBER_BLOCKED, defaultType(membership), membershipId(membership));
        }
        if (membership == null) {
            return CheckinDecision.denied(CheckinDeniedReason.PACKAGE_EXPIRED, CheckinType.PAID, null);
        }
        if (membership.isTrial() && !kycApproved) {
            return CheckinDecision.denied(
                    CheckinDeniedReason.KYC_REQUIRED,
                    CheckinType.TRIAL,
                    membership.id()
            );
        }

        CheckinType type = membership.isTrial() ? CheckinType.TRIAL : CheckinType.PAID;
        return CheckinDecision.allowed(type, membership.id());
    }

    private static CheckinType defaultType(CheckinMembershipAccess membership) {
        if (membership == null) {
            return CheckinType.PAID;
        }
        return membership.isTrial() ? CheckinType.TRIAL : CheckinType.PAID;
    }

    private static Long membershipId(CheckinMembershipAccess membership) {
        return membership == null ? null : membership.id();
    }
}
