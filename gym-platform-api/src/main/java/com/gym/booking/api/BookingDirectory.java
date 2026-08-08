package com.gym.booking.api;

import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface BookingDirectory {
    Optional<BookingRef> findRefByCode(String bookingCode);

    Optional<BookingScheduleRef> findScheduleByCode(String bookingCode);

    Optional<BookingScheduleRef> findScheduleById(long bookingId);

    Optional<BookingPaymentRef> findPaymentRefByCode(String bookingCode);

    Optional<BookingPaymentRef> findPaymentRefById(long bookingId);

    List<BookingRef> findRefsByIds(Collection<Long> bookingIds);

    List<BookingScheduleRef> findSchedulesForResource(
            long branchId,
            String bookingType,
            String resourceType,
            long resourceId,
            OffsetDateTime fromTime,
            OffsetDateTime toTime
    );
}
