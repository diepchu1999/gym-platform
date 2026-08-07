package com.gym.privateroom.application.view;

import java.time.OffsetDateTime;

public record PrivateRoomCalendarItem(
        String bookingCode,
        String status,
        OffsetDateTime startTime,
        OffsetDateTime endTime
) {
}
