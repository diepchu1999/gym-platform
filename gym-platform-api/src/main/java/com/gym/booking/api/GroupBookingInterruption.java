package com.gym.booking.api;

public interface GroupBookingInterruption {
    GroupBookingInterruptionResult interrupt(GroupBookingInterruptionRequest request);
}
