package com.gym.privateroom.application.command;

import com.gym.shared.validation.Validations;

public record PrivateRoomBookingActionCommand(
        String bookingCode,
        String keycloakUserId
) {
    public static PrivateRoomBookingActionCommand from(
            String bookingCode,
            String keycloakUserId
    ) {
        return new PrivateRoomBookingActionCommand(
                Validations.requireText(bookingCode, "bookingCode"),
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }
}
