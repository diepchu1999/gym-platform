package com.gym.booking.application.view;

import com.gym.booking.domain.BookingActorType;
import com.gym.booking.domain.BookingEventType;

import java.time.OffsetDateTime;

public record BookingEventDetail(
        BookingEventType eventType,
        BookingActorType actorType,
        String note,
        OffsetDateTime createdAt
) {
}
