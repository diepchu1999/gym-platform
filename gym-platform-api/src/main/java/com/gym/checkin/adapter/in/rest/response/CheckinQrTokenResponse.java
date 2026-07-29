package com.gym.checkin.adapter.in.rest.response;

import com.gym.checkin.application.view.CheckinQrTokenView;

import java.time.OffsetDateTime;

public record CheckinQrTokenResponse(
        String nonce,
        OffsetDateTime expiresAt
) {
    public static CheckinQrTokenResponse fromDomain(CheckinQrTokenView view) {
        return new CheckinQrTokenResponse(view.nonce(), view.expiresAt());
    }
}
