package com.gym.checkin.adapter.in.rest.response;

import com.gym.checkin.application.view.CheckinScanView;
import com.gym.checkin.domain.CheckinDeniedReason;

public record CheckinScanResponse(
        String result,
        String deniedReason,
        String checkinType,
        MemberResponse member
) {
    public static CheckinScanResponse fromDomain(CheckinScanView view) {
        CheckinDeniedReason reason = view.deniedReason();
        return new CheckinScanResponse(
                view.result().name(),
                reason == null ? null : reason.name(),
                view.checkinType() == null ? null : view.checkinType().name(),
                view.member() == null
                        ? null
                        : new MemberResponse(view.member().code(), view.member().fullName())
        );
    }

    public record MemberResponse(String code, String fullName) {
    }
}
