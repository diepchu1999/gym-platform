package com.gym.massage.application.view;

import java.time.OffsetDateTime;

public record MassageCalendarItem(
        String bookingCode,
        String status,
        OffsetDateTime startTime,
        OffsetDateTime endTime
) {
}
