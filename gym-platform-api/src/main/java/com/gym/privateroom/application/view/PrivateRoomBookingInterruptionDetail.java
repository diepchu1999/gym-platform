package com.gym.privateroom.application.view;

public record PrivateRoomBookingInterruptionDetail(
        String interruptionCode,
        String bookingCode,
        String status,
        String resolution,
        String approvalStatus,
        boolean quotaRestored,
        boolean refundEligible
) {
}
