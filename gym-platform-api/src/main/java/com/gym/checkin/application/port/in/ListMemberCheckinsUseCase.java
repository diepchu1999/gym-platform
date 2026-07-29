package com.gym.checkin.application.port.in;

import com.gym.checkin.application.query.ListMemberCheckinsQuery;
import com.gym.checkin.application.view.CheckinHistoryItem;
import com.gym.shared.api.PageResponse;

@FunctionalInterface
public interface ListMemberCheckinsUseCase {
    PageResponse<CheckinHistoryItem> handle(ListMemberCheckinsQuery query);
}
