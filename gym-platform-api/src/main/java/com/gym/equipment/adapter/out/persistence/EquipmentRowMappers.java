package com.gym.equipment.adapter.out.persistence;

import com.gym.equipment.application.port.out.ReadEquipmentPort;
import com.gym.equipment.domain.EquipmentStatus;
import com.gym.equipment.domain.MaintenancePriority;
import com.gym.equipment.domain.MaintenanceReporterType;
import com.gym.equipment.domain.MaintenanceTicketStatus;
import com.gym.shared.persistence.Rows;
import org.springframework.jdbc.core.RowMapper;

final class EquipmentRowMappers {
    static final RowMapper<ReadEquipmentPort.EquipmentAssetSource> ASSET =
            (rs, rowNum) -> new ReadEquipmentPort.EquipmentAssetSource(
                    Rows.longValue(rs, "id"),
                    Rows.string(rs, "asset_code"),
                    Rows.string(rs, "name"),
                    Rows.string(rs, "category"),
                    Rows.longValue(rs, "branch_id"),
                    Rows.longOrNull(rs, "room_id"),
                    Rows.string(rs, "area"),
                    EquipmentStatus.valueOf(Rows.string(rs, "status")),
                    Rows.localDate(rs, "purchase_date"),
                    Rows.string(rs, "supplier"),
                    Rows.localDate(rs, "next_maintenance_date"),
                    Rows.string(rs, "qr_code"),
                    Rows.dateTime(rs, "created_at"),
                    Rows.dateTime(rs, "updated_at")
            );

    static final RowMapper<ReadEquipmentPort.MaintenanceTicketSource> TICKET =
            (rs, rowNum) -> new ReadEquipmentPort.MaintenanceTicketSource(
                    Rows.longValue(rs, "id"),
                    Rows.string(rs, "ticket_code"),
                    Rows.longValue(rs, "equipment_id"),
                    Rows.string(rs, "asset_code"),
                    Rows.string(rs, "asset_name"),
                    Rows.longValue(rs, "branch_id"),
                    MaintenanceReporterType.valueOf(Rows.string(rs, "reporter_type")),
                    Rows.longValue(rs, "reported_by"),
                    Rows.longValue(rs, "entered_by_staff_id"),
                    Rows.longOrNull(rs, "assigned_to"),
                    Rows.string(rs, "issue_description"),
                    Rows.string(rs, "image_url"),
                    MaintenanceTicketStatus.valueOf(Rows.string(rs, "status")),
                    MaintenancePriority.valueOf(Rows.string(rs, "priority")),
                    Rows.bigDecimal(rs, "cost"),
                    Rows.string(rs, "resolution"),
                    Rows.dateTime(rs, "resolved_at"),
                    Rows.dateTime(rs, "created_at"),
                    Rows.dateTime(rs, "updated_at"),
                    EquipmentStatus.valueOf(Rows.string(rs, "equipment_status"))
            );

    static final RowMapper<ReadEquipmentPort.MaintenanceHistorySource> HISTORY =
            (rs, rowNum) -> new ReadEquipmentPort.MaintenanceHistorySource(
                    Rows.string(rs, "asset_code"),
                    Rows.string(rs, "ticket_code"),
                    Rows.string(rs, "action"),
                    Rows.string(rs, "note"),
                    Rows.bigDecimal(rs, "cost"),
                    Rows.longValue(rs, "performed_by"),
                    Rows.dateTime(rs, "performed_at")
            );

    private EquipmentRowMappers() {
    }
}
