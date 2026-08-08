package com.gym.equipment.application.port.in;

import com.gym.equipment.application.query.GetEquipmentResourceQuery;
import com.gym.equipment.application.query.SearchMaintenanceTicketsQuery;
import com.gym.equipment.application.view.MaintenanceTicketDetail;
import com.gym.shared.api.PageResponse;

public interface QueryMaintenanceTicketUseCase {
    MaintenanceTicketDetail get(GetEquipmentResourceQuery query);

    PageResponse<MaintenanceTicketDetail> search(SearchMaintenanceTicketsQuery query);
}
