package com.gym.privateroom.adapter.in.rest.response;

import com.gym.privateroom.application.view.PrivateRoomBookingCancellationDetail;

public record PrivateRoomBookingCancellationResponse(
        String bookingCode,
        String status,
        boolean quotaReleasedOrRestored,
        boolean refundEligible
) {
    public static PrivateRoomBookingCancellationResponse fromDomain(
            PrivateRoomBookingCancellationDetail detail
    ) {
        return new PrivateRoomBookingCancellationResponse(
                detail.bookingCode(),
                detail.status(),
                detail.quotaReleasedOrRestored(),
                detail.refundEligible()
        );
    }
}
