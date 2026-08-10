package com.gym.massage.application.command;

import com.gym.shared.validation.Validations;

public record MassageBookingActionCommand(String bookingCode, String keycloakUserId) {
    public static MassageBookingActionCommand from(
            String bookingCode,
            String keycloakUserId
    ) {
        return new MassageBookingActionCommand(
                Validations.requireText(bookingCode, "bookingCode"),
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }
}
