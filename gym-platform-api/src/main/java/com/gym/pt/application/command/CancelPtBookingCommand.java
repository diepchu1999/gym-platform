package com.gym.pt.application.command;

import com.gym.shared.validation.Validations;

public record CancelPtBookingCommand(
        String bookingCode,
        CancellationOrigin origin,
        String reason,
        String keycloakUserId
) {
    public static CancelPtBookingCommand from(
            String bookingCode,
            CancellationOrigin origin,
            String reason,
            String keycloakUserId
    ) {
        return new CancelPtBookingCommand(
                Validations.requireText(bookingCode, "bookingCode"),
                origin,
                Validations.requireText(reason, "reason"),
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }

    public enum CancellationOrigin {
        MEMBER,
        GYM
    }
}
