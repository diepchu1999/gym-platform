package com.gym.pt.application.command;

import com.gym.pt.domain.TrainerAvailabilitySchedule;
import com.gym.pt.domain.TrainerAvailabilityWindow;
import com.gym.shared.error.DomainException;
import com.gym.shared.validation.Validations;

import java.util.List;

public record ReplaceTrainerAvailabilityCommand(
        String trainerCode,
        List<TrainerAvailabilityWindow> availability,
        String keycloakUserId
) {
    public static ReplaceTrainerAvailabilityCommand from(
            String trainerCode,
            List<AvailabilityInput> availability,
            String keycloakUserId
    ) {
        return new ReplaceTrainerAvailabilityCommand(
                Validations.requireText(trainerCode, "trainerCode"),
                normalize(availability),
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }

    static List<TrainerAvailabilityWindow> normalize(List<AvailabilityInput> availability) {
        if (availability == null) {
            throw DomainException.validation("availability is required");
        }
        return TrainerAvailabilitySchedule.normalize(availability.stream()
                .map(input -> {
                    if (input == null) {
                        throw DomainException.validation(
                                "availability must not contain null entries"
                        );
                    }
                    return TrainerAvailabilityWindow.from(
                            input.dayOfWeek(),
                            input.startTime(),
                            input.endTime()
                    );
                })
                .toList());
    }

    public record AvailabilityInput(
            Integer dayOfWeek,
            String startTime,
            String endTime
    ) {
    }
}
