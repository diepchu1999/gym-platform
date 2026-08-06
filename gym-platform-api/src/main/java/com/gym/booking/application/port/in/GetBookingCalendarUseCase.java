package com.gym.booking.application.port.in;

import com.gym.booking.application.query.BookingCalendarQuery;
import com.gym.booking.application.view.BookingListItem;

import java.util.List;

public interface GetBookingCalendarUseCase {
    List<BookingListItem> handle(BookingCalendarQuery query);
}
