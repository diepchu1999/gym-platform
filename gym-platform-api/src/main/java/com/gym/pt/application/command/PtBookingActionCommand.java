package com.gym.pt.application.command;

import com.gym.shared.validation.Validations;

public record PtBookingActionCommand(String bookingCode, String keycloakUserId) {
    public static PtBookingActionCommand from(
            String bookingCode,
            String keycloakUserId
    ) {
        return new PtBookingActionCommand(
                Validations.requireText(bookingCode, "bookingCode"),
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }
}
