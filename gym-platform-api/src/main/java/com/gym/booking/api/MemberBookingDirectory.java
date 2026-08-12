package com.gym.booking.api;

import com.gym.shared.api.PageResponse;

import java.util.Optional;

public interface MemberBookingDirectory {
    PageResponse<MemberBookingRef> findPage(long memberId, int pageIndex, int size);

    Optional<MemberBookingRef> findDetail(long memberId, String bookingCode);
}
