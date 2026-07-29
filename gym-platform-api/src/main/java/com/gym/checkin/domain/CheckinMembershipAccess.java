package com.gym.checkin.domain;

import java.util.Objects;

public record CheckinMembershipAccess(
        long id,
        String packageType,
        Integer dailyCheckinLimit
) {
    public CheckinMembershipAccess {
        if (id <= 0) {
            throw new IllegalArgumentException("id must be positive");
        }
        Objects.requireNonNull(packageType, "packageType");
    }
}
