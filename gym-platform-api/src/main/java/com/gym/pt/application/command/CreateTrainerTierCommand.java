package com.gym.pt.application.command;

import com.gym.shared.error.DomainException;
import com.gym.shared.validation.Validations;

public record CreateTrainerTierCommand(
        String name,
        String description,
        int sortOrder,
        String keycloakUserId
) {
    public static CreateTrainerTierCommand from(
            String name,
            String description,
            Integer sortOrder,
            String keycloakUserId
    ) {
        String normalizedName = Validations.requireText(name, "name");
        if (normalizedName.length() > 120) {
            throw DomainException.validation("name must not exceed 120 characters");
        }
        return new CreateTrainerTierCommand(
                normalizedName,
                Validations.trimToNull(description),
                sortOrder == null ? 0 : sortOrder,
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }
}
