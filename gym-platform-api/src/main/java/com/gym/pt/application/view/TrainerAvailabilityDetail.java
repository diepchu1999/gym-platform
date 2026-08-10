package com.gym.pt.application.view;

import java.time.LocalTime;
import java.util.List;

public record TrainerAvailabilityDetail(
        String trainerCode,
        String businessTimeZone,
        List<Window> availability
) {
    public record Window(int dayOfWeek, LocalTime startTime, LocalTime endTime) {
    }
}
