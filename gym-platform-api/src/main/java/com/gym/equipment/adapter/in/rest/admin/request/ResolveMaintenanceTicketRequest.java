package com.gym.equipment.adapter.in.rest.admin.request;

import java.math.BigDecimal;

public record ResolveMaintenanceTicketRequest(
        String resolution,
        BigDecimal cost,
        String resolvedEquipmentStatus,
        String note
) {
}
