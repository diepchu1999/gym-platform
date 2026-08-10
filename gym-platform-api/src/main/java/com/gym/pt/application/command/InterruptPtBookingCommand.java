package com.gym.pt.application.command;

import com.gym.shared.validation.Validations;

public record InterruptPtBookingCommand(
        String bookingCode,
        String reason,
        String keycloakUserId
) {
    public static InterruptPtBookingCommand from(
            String bookingCode,
            String reason,
            String keycloakUserId
    ) {
        return new InterruptPtBookingCommand(
                Validations.requireText(bookingCode, "bookingCode"),
                Validations.requireText(reason, "reason"),
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }
}
