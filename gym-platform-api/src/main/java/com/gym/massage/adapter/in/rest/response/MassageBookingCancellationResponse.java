package com.gym.massage.adapter.in.rest.response;

import com.gym.massage.application.view.MassageBookingCancellationDetail;

public record MassageBookingCancellationResponse(
        String bookingCode,
        String status,
        boolean freeQuotaRestored,
        boolean refundEligible
) {
    public static MassageBookingCancellationResponse fromDomain(
            MassageBookingCancellationDetail detail
    ) {
        return new MassageBookingCancellationResponse(
                detail.bookingCode(),
                detail.status(),
                detail.freeQuotaRestored(),
                detail.refundEligible()
        );
    }
}
