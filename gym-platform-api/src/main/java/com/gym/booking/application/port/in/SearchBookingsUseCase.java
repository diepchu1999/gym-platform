package com.gym.booking.application.port.in;

import com.gym.booking.application.query.SearchBookingsQuery;
import com.gym.booking.application.view.BookingListItem;
import com.gym.shared.api.PageResponse;

public interface SearchBookingsUseCase {
    PageResponse<BookingListItem> handle(SearchBookingsQuery query);
}
