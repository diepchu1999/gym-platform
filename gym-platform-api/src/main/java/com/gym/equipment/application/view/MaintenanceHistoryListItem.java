package com.gym.equipment.application.view;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record MaintenanceHistoryListItem(
        String assetCode,
        String ticketCode,
        String action,
        String note,
        BigDecimal cost,
        String performedByEmployeeCode,
        String performedByName,
        OffsetDateTime performedAt
) {
}
