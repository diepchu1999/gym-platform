package com.gym.checkin.api;

import java.time.LocalDate;
import java.time.OffsetDateTime;

public record MemberCheckinRef(
        String branchCode,
        String branchName,
        String checkinType,
        OffsetDateTime checkinTime,
        LocalDate checkinDate,
        String result,
        String deniedReason
) {
}
