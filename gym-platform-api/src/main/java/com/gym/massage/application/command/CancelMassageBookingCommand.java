package com.gym.massage.application.command;

import com.gym.shared.validation.Enums;
import com.gym.shared.validation.Validations;

public record CancelMassageBookingCommand(
        String bookingCode,
        CancellationOrigin origin,
        String reason,
        String keycloakUserId
) {
    public enum CancellationOrigin {
        MEMBER,
        GYM
    }

    public static CancelMassageBookingCommand from(
            String bookingCode,
            String origin,
            String reason,
            String keycloakUserId
    ) {
        return new CancelMassageBookingCommand(
                Validations.requireText(bookingCode, "bookingCode"),
                Enums.requireStrict(CancellationOrigin.class, "origin", origin),
                Validations.requireText(reason, "reason"),
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }
}
