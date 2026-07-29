package com.gym.checkin.adapter.in.rest.response;

import com.gym.checkin.application.view.CheckinScanView;
import com.gym.checkin.domain.CheckinDeniedReason;

public record CheckinScanResponse(
        String result,
        String deniedReason
) {
    public static CheckinScanResponse fromDomain(CheckinScanView view) {
        CheckinDeniedReason reason = view.deniedReason();
        return new CheckinScanResponse(
                view.result().name(),
                reason == null ? null : reason.name()
        );
    }
}
