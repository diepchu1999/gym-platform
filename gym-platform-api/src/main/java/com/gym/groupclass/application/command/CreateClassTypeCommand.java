package com.gym.groupclass.application.command;

import com.gym.shared.error.DomainException;
import com.gym.shared.validation.Validations;

public record CreateClassTypeCommand(
        String branchCode,
        String name,
        String description,
        String keycloakUserId
) {
    private static final int MAX_NAME_LENGTH = 150;

    public static CreateClassTypeCommand from(
            String branchCode,
            String name,
            String description,
            String keycloakUserId
    ) {
        String normalizedName = Validations.requireText(name, "name");
        if (normalizedName.length() > MAX_NAME_LENGTH) {
            throw DomainException.validation("name must be at most 150 characters");
        }
        return new CreateClassTypeCommand(
                Validations.requireText(branchCode, "branchCode"),
                normalizedName,
                Validations.trimToNull(description),
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }
}
