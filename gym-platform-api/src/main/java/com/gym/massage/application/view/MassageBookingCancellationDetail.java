package com.gym.massage.application.view;

public record MassageBookingCancellationDetail(
        String bookingCode,
        String status,
        boolean freeQuotaRestored,
        boolean refundEligible
) {
}
