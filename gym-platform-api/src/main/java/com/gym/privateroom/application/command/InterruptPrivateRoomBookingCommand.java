package com.gym.privateroom.application.command;

import com.gym.shared.validation.Validations;

public record InterruptPrivateRoomBookingCommand(
        String bookingCode,
        String reason,
        String keycloakUserId
) {
    public static InterruptPrivateRoomBookingCommand from(
            String bookingCode,
            String reason,
            String keycloakUserId
    ) {
        return new InterruptPrivateRoomBookingCommand(
                Validations.requireText(bookingCode, "bookingCode"),
                Validations.requireText(reason, "reason"),
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }
}
