package com.gym.equipment.application.service;

import com.gym.equipment.application.port.out.WriteEquipmentPort;
import com.gym.messaging.api.OutboxRecorder;
import com.gym.staff.api.StaffPrincipalRef;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

@Component
class MaintenanceActivityRecorder {
    private final WriteEquipmentPort writePort;
    private final OutboxRecorder outboxRecorder;
    private final Clock clock;

    MaintenanceActivityRecorder(
            WriteEquipmentPort writePort,
            OutboxRecorder outboxRecorder,
            Clock clock
    ) {
        this.writePort = writePort;
        this.outboxRecorder = outboxRecorder;
        this.clock = clock;
    }

    void record(
            long equipmentId,
            String assetCode,
            Long ticketId,
            String ticketCode,
            String action,
            String note,
            BigDecimal cost,
            StaffPrincipalRef actor
    ) {
        OffsetDateTime occurredAt = OffsetDateTime.now(clock);
        writePort.addHistory(new WriteEquipmentPort.NewMaintenanceHistory(
                equipmentId,
                ticketId,
                action,
                note,
                cost,
                actor.id(),
                occurredAt
        ));
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("eventVersion", 1);
        payload.put("assetCode", assetCode);
        if (ticketCode != null) {
            payload.put("ticketCode", ticketCode);
        }
        payload.put("actorEmployeeCode", actor.employeeCode());
        payload.put("occurredAt", occurredAt.toString());
        outboxRecorder.record(
                ticketId == null ? "equipment_asset" : "maintenance_ticket",
                ticketId == null ? equipmentId : ticketId,
                eventType(action),
                payload
        );
    }

    private static String eventType(String action) {
        StringBuilder result = new StringBuilder("Equipment");
        boolean upper = true;
        for (char character : action.toCharArray()) {
            if (character == '_') {
                upper = true;
            } else {
                result.append(upper ? Character.toUpperCase(character) : Character.toLowerCase(character));
                upper = false;
            }
        }
        return result.toString();
    }
}
