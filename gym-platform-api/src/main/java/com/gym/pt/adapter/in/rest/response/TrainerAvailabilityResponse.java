package com.gym.pt.adapter.in.rest.response;

import com.gym.pt.application.view.TrainerAvailabilityDetail;

import java.time.LocalTime;
import java.util.List;

public record TrainerAvailabilityResponse(
        String trainerCode,
        String businessTimeZone,
        List<Window> availability
) {
    public static TrainerAvailabilityResponse fromDomain(TrainerAvailabilityDetail detail) {
        return new TrainerAvailabilityResponse(
                detail.trainerCode(),
                detail.businessTimeZone(),
                detail.availability().stream().map(Window::fromDomain).toList()
        );
    }

    public record Window(int dayOfWeek, LocalTime startTime, LocalTime endTime) {
        static Window fromDomain(TrainerAvailabilityDetail.Window window) {
            return new Window(
                    window.dayOfWeek(),
                    window.startTime(),
                    window.endTime()
            );
        }
    }
}
