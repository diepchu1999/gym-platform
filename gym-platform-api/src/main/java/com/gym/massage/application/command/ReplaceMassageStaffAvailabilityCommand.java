package com.gym.massage.application.command;

import com.gym.massage.domain.MassageAvailabilitySchedule;
import com.gym.massage.domain.MassageAvailabilityWindow;
import com.gym.shared.error.DomainException;
import com.gym.shared.validation.Validations;

import java.util.List;

public record ReplaceMassageStaffAvailabilityCommand(
        String employeeCode,
        String branchCode,
        List<MassageAvailabilityWindow> availability,
        String keycloakUserId
) {
    public static ReplaceMassageStaffAvailabilityCommand from(
            String employeeCode,
            String branchCode,
            List<AvailabilityInput> availability,
            String keycloakUserId
    ) {
        if (availability == null) {
            throw DomainException.validation("availability is required");
        }
        return new ReplaceMassageStaffAvailabilityCommand(
                Validations.requireText(employeeCode, "employeeCode"),
                Validations.requireText(branchCode, "branchCode"),
                MassageAvailabilitySchedule.normalize(availability.stream()
                        .map(input -> {
                            if (input == null) {
                                throw DomainException.validation(
                                        "availability must not contain null entries"
                                );
                            }
                            return MassageAvailabilityWindow.from(
                                    input.dayOfWeek(), input.startTime(), input.endTime()
                            );
                        })
                        .toList()),
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }

    public record AvailabilityInput(Integer dayOfWeek, String startTime, String endTime) {
    }
}
