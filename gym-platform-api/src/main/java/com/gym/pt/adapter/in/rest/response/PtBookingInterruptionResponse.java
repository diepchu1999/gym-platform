package com.gym.pt.adapter.in.rest.response;

import com.gym.pt.application.view.PtBookingInterruptionDetail;

public record PtBookingInterruptionResponse(
        String interruptionCode,
        String bookingCode,
        String status,
        String resolution,
        String approvalStatus,
        boolean restorationEligible,
        boolean refundEligible,
        boolean quotaRestorationEligible
) {
    public static PtBookingInterruptionResponse fromDomain(
            PtBookingInterruptionDetail detail
    ) {
        return new PtBookingInterruptionResponse(
                detail.interruptionCode(),
                detail.bookingCode(),
                detail.status(),
                detail.resolution(),
                detail.approvalStatus(),
                detail.restorationEligible(),
                detail.refundEligible(),
                detail.quotaRestorationEligible()
        );
    }
}
