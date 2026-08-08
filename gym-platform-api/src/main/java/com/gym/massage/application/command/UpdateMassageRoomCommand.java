package com.gym.massage.application.command;

import com.gym.shared.validation.Validations;

public record UpdateMassageRoomCommand(
        String roomCode,
        String name,
        String keycloakUserId
) {
    public static UpdateMassageRoomCommand from(
            String roomCode,
            String name,
            String keycloakUserId
    ) {
        return new UpdateMassageRoomCommand(
                Validations.requireText(roomCode, "roomCode"),
                MassageCommandValidation.requireRoomName(name),
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }
}
