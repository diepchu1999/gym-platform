package com.gym.massage.application.command;

import com.gym.shared.validation.Validations;

public record CreateMassageRoomCommand(
        String branchCode,
        String branchRoomCode,
        String name,
        String keycloakUserId
) {
    public static CreateMassageRoomCommand from(
            String branchCode,
            String branchRoomCode,
            String name,
            String keycloakUserId
    ) {
        return new CreateMassageRoomCommand(
                Validations.requireText(branchCode, "branchCode"),
                Validations.requireText(branchRoomCode, "branchRoomCode"),
                MassageCommandValidation.requireRoomName(name),
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }
}
