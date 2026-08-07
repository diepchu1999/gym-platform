package com.gym.pt.application.command;

import com.gym.pt.domain.TrainerAvailabilityWindow;
import com.gym.shared.validation.Validations;

import java.util.List;

public record ReplaceOwnTrainerAvailabilityCommand(
        List<TrainerAvailabilityWindow> availability,
        String keycloakUserId
) {
    public static ReplaceOwnTrainerAvailabilityCommand from(
            List<ReplaceTrainerAvailabilityCommand.AvailabilityInput> availability,
            String keycloakUserId
    ) {
        return new ReplaceOwnTrainerAvailabilityCommand(
                ReplaceTrainerAvailabilityCommand.normalize(availability),
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }
}
