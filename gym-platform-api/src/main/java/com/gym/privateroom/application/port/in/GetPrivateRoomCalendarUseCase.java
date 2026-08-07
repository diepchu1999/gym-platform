package com.gym.privateroom.application.port.in;

import com.gym.privateroom.application.query.GetPrivateRoomCalendarQuery;
import com.gym.privateroom.application.view.PrivateRoomCalendarItem;

import java.util.List;

public interface GetPrivateRoomCalendarUseCase {
    List<PrivateRoomCalendarItem> handle(GetPrivateRoomCalendarQuery query);
}
