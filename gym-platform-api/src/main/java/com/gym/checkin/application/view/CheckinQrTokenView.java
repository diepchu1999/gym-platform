package com.gym.checkin.application.view;

import java.time.OffsetDateTime;

public record CheckinQrTokenView(
        String nonce,
        OffsetDateTime expiresAt
) {
}
