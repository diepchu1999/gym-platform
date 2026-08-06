package com.gym.booking.domain;

import com.gym.shared.error.DomainException;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.EnumSet;
import java.util.Set;

public final class BookingCancellationPolicy {
    private static final Duration REFUND_CUTOFF = Duration.ofHours(10);
    private static final Set<BookingStatus> MEMBER_CANCELLABLE = EnumSet.of(
            BookingStatus.PENDING_PAYMENT,
            BookingStatus.CONFIRMED,
            BookingStatus.WAITING_CUSTOMER_CONFIRMATION
    );
    private static final Set<BookingStatus> GYM_CANCELLABLE = EnumSet.of(
            BookingStatus.PENDING_PAYMENT,
            BookingStatus.CONFIRMED,
            BookingStatus.WAITING_CUSTOMER_CONFIRMATION
    );

    private BookingCancellationPolicy() {
    }

    public static RestorationEligibility evaluate(
            Booking booking,
            BookingCancellationOrigin origin,
            OffsetDateTime cancelledAt
    ) {
        requireCancellable(booking, origin);

        boolean outsideCutoff = !cancelledAt.isAfter(
                booking.period().startTime().minus(REFUND_CUTOFF)
        );
        boolean restorationEligible = origin == BookingCancellationOrigin.GYM || outsideCutoff;
        return RestorationEligibilityPolicy.evaluate(booking, restorationEligible);
    }

    private static void requireCancellable(
            Booking booking,
            BookingCancellationOrigin origin
    ) {
        Set<BookingStatus> allowed = origin == BookingCancellationOrigin.GYM
                ? GYM_CANCELLABLE
                : MEMBER_CANCELLABLE;
        if (!allowed.contains(booking.status())) {
            throw DomainException.conflict(
                    "Booking cannot be cancelled from status " + booking.status()
                            + " by " + origin
            );
        }
    }
}
