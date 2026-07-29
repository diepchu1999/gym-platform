package com.gym.checkin.application.view;

import com.gym.checkin.domain.CheckinDeniedReason;
import com.gym.checkin.domain.CheckinResult;

public record CheckinScanView(
        CheckinResult result,
        CheckinDeniedReason deniedReason
) {
}
