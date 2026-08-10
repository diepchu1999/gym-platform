package com.gym.massage.adapter.in.rest.response;

import com.gym.massage.application.view.MassageStaffAvailabilityDetail;

import java.time.LocalTime;
import java.util.List;

public record MassageStaffAvailabilityResponse(
        String employeeCode,
        String fullName,
        String branchCode,
        String businessTimeZone,
        List<Window> availability
) {
    public static MassageStaffAvailabilityResponse fromDomain(
            MassageStaffAvailabilityDetail detail
    ) {
        return new MassageStaffAvailabilityResponse(
                detail.employeeCode(),
                detail.fullName(),
                detail.branchCode(),
                detail.businessTimeZone(),
                detail.availability().stream()
                        .map(window -> new Window(
                                window.dayOfWeek(),
                                window.startTime(),
                                window.endTime()
                        ))
                        .toList()
        );
    }

    public record Window(int dayOfWeek, LocalTime startTime, LocalTime endTime) {
    }
}
