package com.gym.privateroom.application.view;

public record PrivateRoomBookingCancellationDetail(
        String bookingCode,
        String status,
        boolean quotaReleasedOrRestored,
        boolean refundEligible
) {
}
