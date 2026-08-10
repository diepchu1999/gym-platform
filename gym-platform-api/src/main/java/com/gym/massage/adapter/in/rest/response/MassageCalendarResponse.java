package com.gym.massage.adapter.in.rest.response;

import com.gym.massage.application.view.MassageCalendarItem;

import java.time.OffsetDateTime;

public record MassageCalendarResponse(
        String bookingCode,
        String status,
        OffsetDateTime startTime,
        OffsetDateTime endTime
) {
    public static MassageCalendarResponse fromDomain(MassageCalendarItem item) {
        return new MassageCalendarResponse(
                item.bookingCode(),
                item.status(),
                item.startTime(),
                item.endTime()
        );
    }
}
