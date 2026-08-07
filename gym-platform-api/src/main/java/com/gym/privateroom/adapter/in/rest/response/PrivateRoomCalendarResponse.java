package com.gym.privateroom.adapter.in.rest.response;

import com.gym.privateroom.application.view.PrivateRoomCalendarItem;

import java.time.OffsetDateTime;

public record PrivateRoomCalendarResponse(
        String bookingCode,
        String status,
        OffsetDateTime startTime,
        OffsetDateTime endTime
) {
    public static PrivateRoomCalendarResponse fromDomain(PrivateRoomCalendarItem item) {
        return new PrivateRoomCalendarResponse(
                item.bookingCode(),
                item.status(),
                item.startTime(),
                item.endTime()
        );
    }
}
