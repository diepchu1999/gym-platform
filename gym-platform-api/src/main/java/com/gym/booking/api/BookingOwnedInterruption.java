package com.gym.booking.api;

public interface BookingOwnedInterruption {
    BookingInterruptionRef interrupt(BookingOwnedInterruptionRequest request);

    BookingResourceReassignmentRef reassignResource(
            BookingOwnedResourceReassignmentRequest request
    );
}
