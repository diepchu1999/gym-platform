package com.gym.massage.application.query;

import com.gym.shared.validation.Validations;

public record GetMassageRoomQuery(String roomCode, String keycloakUserId) {
    public static GetMassageRoomQuery from(String roomCode, String keycloakUserId) {
        return new GetMassageRoomQuery(
                Validations.requireText(roomCode, "roomCode"),
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }
}
