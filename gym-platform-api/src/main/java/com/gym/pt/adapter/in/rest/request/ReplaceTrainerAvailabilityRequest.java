package com.gym.pt.adapter.in.rest.request;

import com.gym.pt.application.command.ReplaceTrainerAvailabilityCommand;

import java.util.List;

public record ReplaceTrainerAvailabilityRequest(List<Window> availability) {
    public List<ReplaceTrainerAvailabilityCommand.AvailabilityInput> toInputs() {
        if (availability == null) {
            return null;
        }
        return availability.stream()
                .map(window -> window == null ? null : window.toInput())
                .toList();
    }

    public record Window(Integer dayOfWeek, String startTime, String endTime) {
        ReplaceTrainerAvailabilityCommand.AvailabilityInput toInput() {
            return new ReplaceTrainerAvailabilityCommand.AvailabilityInput(
                    dayOfWeek,
                    startTime,
                    endTime
            );
        }
    }
}
