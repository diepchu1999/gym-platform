package com.gym.checkin.domain;

public final class CheckinAccessPolicy {
    private static final String ACTIVE_MEMBER_STATUS = "ACTIVE";
    private static final String TRIAL_PACKAGE_TYPE = "TRIAL";
    private static final Integer TRIAL_DAILY_LIMIT = 1;

    public CheckinDecision evaluate(
            boolean branchActive,
            String memberStatus,
            CheckinMembershipAccess membership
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

        CheckinType type = isTrial(membership) ? CheckinType.TRIAL : CheckinType.PAID;
        return CheckinDecision.allowed(type, membership.id());
    }

    private static boolean isTrial(CheckinMembershipAccess membership) {
        return TRIAL_PACKAGE_TYPE.equals(membership.packageType())
                || TRIAL_DAILY_LIMIT.equals(membership.dailyCheckinLimit());
    }

    private static CheckinType defaultType(CheckinMembershipAccess membership) {
        if (membership == null) {
            return CheckinType.PAID;
        }
        return isTrial(membership) ? CheckinType.TRIAL : CheckinType.PAID;
    }

    private static Long membershipId(CheckinMembershipAccess membership) {
        return membership == null ? null : membership.id();
    }
}
