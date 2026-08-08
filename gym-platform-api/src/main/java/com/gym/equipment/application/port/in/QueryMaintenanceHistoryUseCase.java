package com.gym.equipment.application.port.in;

import com.gym.equipment.application.query.SearchMaintenanceHistoryQuery;
import com.gym.equipment.application.view.MaintenanceHistoryListItem;
import com.gym.shared.api.PageResponse;

public interface QueryMaintenanceHistoryUseCase {
    PageResponse<MaintenanceHistoryListItem> search(SearchMaintenanceHistoryQuery query);
}
