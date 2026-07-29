package com.gym.checkin.domain;

import java.util.Objects;

public record CheckinDecision(
        CheckinResult result,
        CheckinDeniedReason deniedReason,
        CheckinType type,
        Long membershipId
) {
    public static CheckinDecision allowed(CheckinType type, long membershipId) {
        return new CheckinDecision(CheckinResult.ALLOWED, null, Objects.requireNonNull(type, "type"), membershipId);
    }

    public static CheckinDecision denied(CheckinDeniedReason reason, CheckinType type, Long membershipId) {
        return new CheckinDecision(
                CheckinResult.DENIED,
                Objects.requireNonNull(reason, "reason"),
                Objects.requireNonNull(type, "type"),
                membershipId
        );
    }

    public boolean allowed() {
        return result == CheckinResult.ALLOWED;
    }
}
