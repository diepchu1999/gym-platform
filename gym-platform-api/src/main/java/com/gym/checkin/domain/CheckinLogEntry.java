package com.gym.checkin.domain;

import java.time.LocalDate;
import java.time.OffsetDateTime;

public record CheckinLogEntry(
        long memberId,
        long branchId,
        Long membershipId,
        CheckinType checkinType,
        OffsetDateTime checkinTime,
        LocalDate checkinDate,
        CheckinResult result,
        CheckinDeniedReason deniedReason,
        String deviceId
) {
}
