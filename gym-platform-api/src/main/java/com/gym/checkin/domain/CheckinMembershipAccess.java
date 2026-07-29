package com.gym.checkin.domain;

import java.util.Objects;

public record CheckinMembershipAccess(
        long id,
        String packageType,
        Integer dailyCheckinLimit
) {
    private static final String TRIAL_PACKAGE_TYPE = "TRIAL";

    public CheckinMembershipAccess {
        if (id <= 0) {
            throw new IllegalArgumentException("id must be positive");
        }
        Objects.requireNonNull(packageType, "packageType");
    }

    public boolean isTrial() {
        return TRIAL_PACKAGE_TYPE.equals(packageType);
    }
}
