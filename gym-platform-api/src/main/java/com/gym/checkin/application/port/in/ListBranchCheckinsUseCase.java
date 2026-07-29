package com.gym.checkin.application.port.in;

import com.gym.checkin.application.query.ListBranchCheckinsQuery;
import com.gym.checkin.application.view.CheckinHistoryItem;
import com.gym.shared.api.PageResponse;

@FunctionalInterface
public interface ListBranchCheckinsUseCase {
    PageResponse<CheckinHistoryItem> handle(ListBranchCheckinsQuery query);
}
