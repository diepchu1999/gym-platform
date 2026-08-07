package com.gym.groupclass.application.port.in;

import com.gym.groupclass.application.query.ListClassBookingsQuery;
import com.gym.groupclass.application.view.ClassBookingDetail;

import java.util.List;

public interface ListClassBookingsUseCase {
    List<ClassBookingDetail> handle(ListClassBookingsQuery query);
}
