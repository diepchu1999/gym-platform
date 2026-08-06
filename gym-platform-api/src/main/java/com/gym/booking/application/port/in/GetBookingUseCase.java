package com.gym.booking.application.port.in;

import com.gym.booking.application.query.GetBookingQuery;
import com.gym.booking.application.view.BookingDetail;

public interface GetBookingUseCase {
    BookingDetail handle(GetBookingQuery query);
}
