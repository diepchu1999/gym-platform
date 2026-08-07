package com.gym.privateroom.application.command;

import com.gym.shared.validation.Validations;

public record PrivateRoomActionCommand(String privateRoomCode, String keycloakUserId) {
    public static PrivateRoomActionCommand from(
            String privateRoomCode,
            String keycloakUserId
    ) {
        return new PrivateRoomActionCommand(
                Validations.requireText(privateRoomCode, "privateRoomCode"),
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }
}
