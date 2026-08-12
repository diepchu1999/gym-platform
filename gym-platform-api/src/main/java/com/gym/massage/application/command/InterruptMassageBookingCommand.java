package com.gym.massage.application.command;

import com.gym.shared.validation.Validations;

public record InterruptMassageBookingCommand(
        String bookingCode,
        String reason,
        String keycloakUserId
) {
    public static InterruptMassageBookingCommand from(
            String bookingCode,
            String reason,
            String keycloakUserId
    ) {
        return new InterruptMassageBookingCommand(
                Validations.requireText(bookingCode, "bookingCode"),
                Validations.requireText(reason, "reason"),
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }
}
