package com.gym.checkin.application.view;

import com.gym.checkin.domain.CheckinDeniedReason;
import com.gym.checkin.domain.CheckinResult;
import com.gym.checkin.domain.CheckinType;

import java.time.LocalDate;
import java.time.OffsetDateTime;

public record CheckinHistoryItem(
        String memberCode,
        String memberName,
        String branchCode,
        String branchName,
        CheckinType checkinType,
        OffsetDateTime checkinTime,
        LocalDate checkinDate,
        CheckinResult result,
        CheckinDeniedReason deniedReason,
        String deviceId
) {
}
