package com.gym.pt.adapter.in.rest.response;

import com.gym.pt.application.view.PtBookingCancellationDetail;

public record PtBookingCancellationResponse(
        String bookingCode,
        String status,
        boolean entitlementRestored
) {
    public static PtBookingCancellationResponse fromDomain(
            PtBookingCancellationDetail detail
    ) {
        return new PtBookingCancellationResponse(
                detail.bookingCode(),
                detail.status(),
                detail.entitlementRestored()
        );
    }
}
