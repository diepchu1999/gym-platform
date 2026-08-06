package com.gym.booking.domain;

import com.gym.shared.error.DomainException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BookingCancellationPolicyTests {
    private static final OffsetDateTime START = OffsetDateTime.parse("2026-08-05T20:00:00+07:00");

    @Test
    void memberCancellationAtExactlyTenHoursIsRefundEligible() {
        Booking booking = booking(
                BookingStatus.CONFIRMED,
                BookingPaymentStatus.PAID,
                null,
                null
        );

        RestorationEligibility result = BookingCancellationPolicy.evaluate(
                booking,
                BookingCancellationOrigin.MEMBER,
                START.minusHours(10)
        );

        assertTrue(result.restorationEligible());
        assertTrue(result.refundEligible());
        assertFalse(result.quotaRestorationEligible());
    }

    @Test
    void memberCancellationInsideTenHoursDoesNotRestoreQuota() {
        Booking booking = booking(
                BookingStatus.WAITING_CUSTOMER_CONFIRMATION,
                null,
                BookingQuotaType.MASSAGE_FREE,
                BigDecimal.ONE
        );

        RestorationEligibility result = BookingCancellationPolicy.evaluate(
                booking,
                BookingCancellationOrigin.MEMBER,
                START.minusHours(9).minusMinutes(59)
        );

        assertFalse(result.restorationEligible());
        assertFalse(result.refundEligible());
        assertFalse(result.quotaRestorationEligible());
    }

    @Test
    void gymCancellationInsideTenHoursIsRefundEligible() {
        Booking booking = booking(
                BookingStatus.CONFIRMED,
                BookingPaymentStatus.PAID,
                null,
                null
        );

        RestorationEligibility result = BookingCancellationPolicy.evaluate(
                booking,
                BookingCancellationOrigin.GYM,
                START.minusMinutes(5)
        );

        assertTrue(result.restorationEligible());
        assertTrue(result.refundEligible());
    }

    @Test
    void cancellationAfterCheckInIsRejected() {
        Booking booking = booking(BookingStatus.CHECKED_IN, BookingPaymentStatus.PAID, null, null);

        assertThrows(
                DomainException.class,
                () -> BookingCancellationPolicy.evaluate(
                        booking,
                        BookingCancellationOrigin.GYM,
                        START.minusMinutes(1)
                )
        );
    }

    private static Booking booking(
            BookingStatus status,
            BookingPaymentStatus paymentStatus,
            BookingQuotaType quotaType,
            BigDecimal quotaAmount
    ) {
        return new Booking(
                1L,
                "BKG-000001",
                BookingType.MASSAGE,
                2L,
                3L,
                BookingPeriod.of(START, START.plusHours(1)),
                status,
                paymentStatus,
                quotaType,
                quotaAmount,
                null,
                null,
                0L
        );
    }
}
