package com.gym.privateroom.application.command;

import com.gym.shared.validation.Enums;
import com.gym.shared.validation.Validations;

public record CancelPrivateRoomBookingCommand(
        String bookingCode,
        CancellationOrigin origin,
        String reason,
        String keycloakUserId
) {
    public enum CancellationOrigin {
        MEMBER,
        GYM
    }

    public static CancelPrivateRoomBookingCommand from(
            String bookingCode,
            String origin,
            String reason,
            String keycloakUserId
    ) {
        return new CancelPrivateRoomBookingCommand(
                Validations.requireText(bookingCode, "bookingCode"),
                Enums.requireStrict(CancellationOrigin.class, "origin", origin),
                Validations.requireText(reason, "reason"),
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }
}
