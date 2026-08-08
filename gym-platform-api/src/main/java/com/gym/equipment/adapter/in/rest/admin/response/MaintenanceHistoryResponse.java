package com.gym.equipment.adapter.in.rest.admin.response;

import com.gym.equipment.application.view.MaintenanceHistoryListItem;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record MaintenanceHistoryResponse(
        String assetCode,
        String ticketCode,
        String action,
        String note,
        BigDecimal cost,
        String performedByEmployeeCode,
        String performedByName,
        OffsetDateTime performedAt
) {
    public static MaintenanceHistoryResponse fromDomain(
            MaintenanceHistoryListItem item
    ) {
        return new MaintenanceHistoryResponse(
                item.assetCode(),
                item.ticketCode(),
                item.action(),
                item.note(),
                item.cost(),
                item.performedByEmployeeCode(),
                item.performedByName(),
                item.performedAt()
        );
    }
}
