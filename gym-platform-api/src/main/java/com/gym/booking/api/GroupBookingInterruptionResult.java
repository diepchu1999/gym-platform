package com.gym.booking.api;

import java.util.List;

public record GroupBookingInterruptionResult(
        List<BookingInterruptionRef> interruptions,
        int ignoredTerminalBookings
) {
}
