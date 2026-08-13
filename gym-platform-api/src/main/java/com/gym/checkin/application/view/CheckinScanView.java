package com.gym.checkin.application.view;

import com.gym.checkin.domain.CheckinDeniedReason;
import com.gym.checkin.domain.CheckinResult;
import com.gym.checkin.domain.CheckinType;

public record CheckinScanView(
        CheckinResult result,
        CheckinDeniedReason deniedReason,
        CheckinType checkinType,
        CheckinMemberView member
) {
}
