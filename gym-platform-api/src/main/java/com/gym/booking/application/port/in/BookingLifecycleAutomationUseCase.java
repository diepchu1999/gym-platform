package com.gym.booking.application.port.in;

import com.gym.booking.domain.BookingPeriod;
import com.gym.booking.domain.BookingResource;

import java.time.OffsetDateTime;
import java.util.List;

public interface BookingLifecycleAutomationUseCase {
    void expireOverlappingHolds(
            BookingPeriod period,
            List<BookingResource> resources,
            OffsetDateTime expiredAt
    );

    int expireNextHoldBatch();

    int markNextNoShowBatch();
}
