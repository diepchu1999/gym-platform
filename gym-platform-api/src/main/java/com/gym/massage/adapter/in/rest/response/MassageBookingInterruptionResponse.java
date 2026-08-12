package com.gym.massage.adapter.in.rest.response;

import com.gym.massage.application.view.MassageBookingInterruptionDetail;

public record MassageBookingInterruptionResponse(
        String interruptionCode,
        String bookingCode,
        String status,
        String resolution,
        String approvalStatus,
        boolean refundEligible,
        boolean recoveryCreditEligible
) {
    public static MassageBookingInterruptionResponse fromDomain(
            MassageBookingInterruptionDetail detail
    ) {
        return new MassageBookingInterruptionResponse(
                detail.interruptionCode(),
                detail.bookingCode(),
                detail.status(),
                detail.resolution(),
                detail.approvalStatus(),
                detail.refundEligible(),
                detail.recoveryCreditEligible()
        );
    }
}
