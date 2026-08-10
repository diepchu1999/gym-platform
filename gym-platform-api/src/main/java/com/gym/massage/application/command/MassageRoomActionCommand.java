package com.gym.massage.application.command;

import com.gym.shared.validation.Validations;

public record MassageRoomActionCommand(String roomCode, String keycloakUserId) {
    public static MassageRoomActionCommand from(String roomCode, String keycloakUserId) {
        return new MassageRoomActionCommand(
                Validations.requireText(roomCode, "roomCode"),
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }
}
