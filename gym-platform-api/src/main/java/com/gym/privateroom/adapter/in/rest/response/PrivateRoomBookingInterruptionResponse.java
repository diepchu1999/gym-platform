package com.gym.privateroom.adapter.in.rest.response;

import com.gym.privateroom.application.view.PrivateRoomBookingInterruptionDetail;

public record PrivateRoomBookingInterruptionResponse(
        String interruptionCode,
        String bookingCode,
        String status,
        String resolution,
        String approvalStatus,
        boolean quotaRestored,
        boolean refundEligible
) {
    public static PrivateRoomBookingInterruptionResponse fromDomain(
            PrivateRoomBookingInterruptionDetail detail
    ) {
        return new PrivateRoomBookingInterruptionResponse(
                detail.interruptionCode(),
                detail.bookingCode(),
                detail.status(),
                detail.resolution(),
                detail.approvalStatus(),
                detail.quotaRestored(),
                detail.refundEligible()
        );
    }
}
