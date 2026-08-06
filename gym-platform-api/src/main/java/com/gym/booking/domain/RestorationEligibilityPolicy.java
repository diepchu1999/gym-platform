package com.gym.booking.domain;

public final class RestorationEligibilityPolicy {
    private RestorationEligibilityPolicy() {
    }

    public static RestorationEligibility evaluate(
            Booking booking,
            boolean restorationEligible
    ) {
        boolean refundEligible = restorationEligible
                && booking.paymentStatus() == BookingPaymentStatus.PAID;
        boolean quotaRestorationEligible = restorationEligible
                && booking.usedQuotaType() != null
                && booking.usedQuotaAmount() != null
                && booking.usedQuotaAmount().signum() > 0;
        return new RestorationEligibility(
                restorationEligible,
                refundEligible,
                quotaRestorationEligible
        );
    }
}
