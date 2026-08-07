package com.gym.groupclass.adapter.in.rest.response;

import com.gym.groupclass.application.view.ClassBookingCancellationDetail;

public record ClassBookingCancellationResponse(
        String bookingCode,
        String status,
        boolean entitlementRestored
) {
    public static ClassBookingCancellationResponse fromDomain(
            ClassBookingCancellationDetail detail
    ) {
        return new ClassBookingCancellationResponse(
                detail.bookingCode(),
                detail.status(),
                detail.entitlementRestored()
        );
    }
}
