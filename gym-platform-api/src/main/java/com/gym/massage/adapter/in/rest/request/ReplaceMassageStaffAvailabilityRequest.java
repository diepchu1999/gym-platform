package com.gym.massage.adapter.in.rest.request;

import com.gym.massage.application.command.ReplaceMassageStaffAvailabilityCommand;

import java.util.List;

public record ReplaceMassageStaffAvailabilityRequest(List<Window> availability) {
    public List<ReplaceMassageStaffAvailabilityCommand.AvailabilityInput> toInputs() {
        if (availability == null) {
            return null;
        }
        return availability.stream()
                .map(window -> window == null ? null : window.toInput())
                .toList();
    }

    public record Window(Integer dayOfWeek, String startTime, String endTime) {
        ReplaceMassageStaffAvailabilityCommand.AvailabilityInput toInput() {
            return new ReplaceMassageStaffAvailabilityCommand.AvailabilityInput(
                    dayOfWeek,
                    startTime,
                    endTime
            );
        }
    }
}
