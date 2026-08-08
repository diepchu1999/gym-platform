package com.gym.massage.application.view;

import java.time.LocalTime;
import java.util.List;

public record MassageStaffAvailabilityDetail(
        String employeeCode,
        String fullName,
        String branchCode,
        String businessTimeZone,
        List<Window> availability
) {
    public record Window(int dayOfWeek, LocalTime startTime, LocalTime endTime) {
    }
}
