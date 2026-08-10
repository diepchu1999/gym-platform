package com.gym.pt.application.command;

import com.gym.pt.domain.TrainerTierStatus;
import com.gym.shared.error.DomainException;
import com.gym.shared.validation.Enums;
import com.gym.shared.validation.Validations;

public record UpdateTrainerTierCommand(
        String tierCode,
        String name,
        String description,
        TrainerTierStatus status,
        int sortOrder,
        String keycloakUserId
) {
    public static UpdateTrainerTierCommand from(
            String tierCode,
            String name,
            String description,
            String status,
            Integer sortOrder,
            String keycloakUserId
    ) {
        String normalizedName = Validations.requireText(name, "name");
        if (normalizedName.length() > 120) {
            throw DomainException.validation("name must not exceed 120 characters");
        }
        return new UpdateTrainerTierCommand(
                Validations.requireText(tierCode, "tierCode"),
                normalizedName,
                Validations.trimToNull(description),
                Enums.requireStrict(TrainerTierStatus.class, "status", status),
                sortOrder == null ? 0 : sortOrder,
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }
}
