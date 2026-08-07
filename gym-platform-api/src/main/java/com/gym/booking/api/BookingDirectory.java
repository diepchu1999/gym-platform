package com.gym.booking.api;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface BookingDirectory {
    Optional<BookingRef> findRefByCode(String bookingCode);

    Optional<BookingScheduleRef> findScheduleByCode(String bookingCode);

    List<BookingRef> findRefsByIds(Collection<Long> bookingIds);
}
