package com.gym.privateroom.application.query;

import com.gym.shared.validation.Validations;

public record GetPrivateRoomQuery(String privateRoomCode, String keycloakUserId) {
    public static GetPrivateRoomQuery from(String privateRoomCode, String keycloakUserId) {
        return new GetPrivateRoomQuery(
                Validations.requireText(privateRoomCode, "privateRoomCode"),
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }
}
