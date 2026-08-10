package com.gym.massage.application.port.in;

import com.gym.massage.application.query.GetMassageCalendarQuery;
import com.gym.massage.application.query.GetMassageStaffAvailabilityQuery;
import com.gym.massage.application.view.MassageCalendarItem;
import com.gym.massage.application.view.MassageStaffAvailabilityDetail;

import java.util.List;

public interface QueryMassageScheduleUseCase {
    MassageStaffAvailabilityDetail getAvailability(GetMassageStaffAvailabilityQuery query);

    List<MassageCalendarItem> roomCalendar(GetMassageCalendarQuery query);

    List<MassageCalendarItem> staffCalendar(GetMassageCalendarQuery query);
}
