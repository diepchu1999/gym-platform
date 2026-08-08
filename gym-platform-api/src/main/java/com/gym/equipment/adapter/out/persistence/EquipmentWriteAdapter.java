package com.gym.equipment.adapter.out.persistence;

import com.gym.equipment.application.port.out.WriteEquipmentPort;
import com.gym.equipment.domain.EquipmentStatus;
import com.gym.shared.persistence.Rows;
import com.gym.shared.sql.SqlLoader;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Types;

@Repository
class EquipmentWriteAdapter implements WriteEquipmentPort {
    private final NamedParameterJdbcTemplate jdbc;
    private final SqlLoader sql;

    EquipmentWriteAdapter(NamedParameterJdbcTemplate jdbc, SqlLoader sql) {
        this.jdbc = jdbc;
        this.sql = sql;
    }

    @Override
    public InsertedResource createAsset(NewEquipmentAsset asset) {
        InsertedResource inserted = jdbc.queryForObject(
                sql.load(EquipmentSqlPaths.INSERT_ASSET),
                assetParameters(asset),
                (rs, rowNum) -> new InsertedResource(
                        Rows.longValue(rs, "id"),
                        Rows.string(rs, "asset_code")
                )
        );
        if (inserted == null) {
            throw new IllegalStateException("Equipment asset insert returned no row");
        }
        return inserted;
    }

    @Override
    public int updateAsset(EquipmentAssetUpdate asset) {
        return jdbc.update(
                sql.load(EquipmentSqlPaths.UPDATE_ASSET),
                new MapSqlParameterSource()
                        .addValue("assetCode", asset.assetCode(), Types.VARCHAR)
                        .addValue("name", asset.name(), Types.VARCHAR)
                        .addValue("category", asset.category(), Types.VARCHAR)
                        .addValue("roomId", asset.roomId(), Types.BIGINT)
                        .addValue("area", asset.area(), Types.VARCHAR)
                        .addValue("purchaseDate", asset.purchaseDate(), Types.DATE)
                        .addValue("supplier", asset.supplier(), Types.VARCHAR)
                        .addValue(
                                "nextMaintenanceDate",
                                asset.nextMaintenanceDate(),
                                Types.DATE
                        )
                        .addValue("qrCode", asset.qrCode(), Types.VARCHAR)
        );
    }

    @Override
    public int changeOperationalStatus(
            String assetCode,
            EquipmentStatus expected,
            EquipmentStatus target
    ) {
        return changeStatus(
                EquipmentSqlPaths.CHANGE_ASSET_STATUS,
                assetCode,
                expected,
                target
        );
    }

    @Override
    public int markBroken(String assetCode, EquipmentStatus expected) {
        return changeStatus(
                EquipmentSqlPaths.MARK_ASSET_BROKEN,
                assetCode,
                expected,
                EquipmentStatus.BROKEN
        );
    }

    @Override
    public int markUnderMaintenance(String assetCode, EquipmentStatus expected) {
        return changeStatus(
                EquipmentSqlPaths.MARK_ASSET_UNDER_MAINTENANCE,
                assetCode,
                expected,
                EquipmentStatus.UNDER_MAINTENANCE
        );
    }

    @Override
    public int markResolved(
            String assetCode,
            EquipmentStatus target,
            EquipmentStatus expected
    ) {
        return changeStatus(
                EquipmentSqlPaths.MARK_ASSET_RESOLVED,
                assetCode,
                expected,
                target
        );
    }

    @Override
    public InsertedResource createTicket(NewMaintenanceTicket ticket) {
        InsertedResource inserted = jdbc.queryForObject(
                sql.load(EquipmentSqlPaths.INSERT_TICKET),
                new MapSqlParameterSource()
                        .addValue("equipmentId", ticket.equipmentId(), Types.BIGINT)
                        .addValue("branchId", ticket.branchId(), Types.BIGINT)
                        .addValue(
                                "reporterType",
                                ticket.reporterType().name(),
                                Types.VARCHAR
                        )
                        .addValue("reportedBy", ticket.reportedBy(), Types.BIGINT)
                        .addValue(
                                "enteredByStaffId",
                                ticket.enteredByStaffId(),
                                Types.BIGINT
                        )
                        .addValue(
                                "issueDescription",
                                ticket.issueDescription(),
                                Types.VARCHAR
                        )
                        .addValue("imageKey", ticket.imageKey(), Types.VARCHAR)
                        .addValue("priority", ticket.priority().name(), Types.VARCHAR),
                (rs, rowNum) -> new InsertedResource(
                        Rows.longValue(rs, "id"),
                        Rows.string(rs, "ticket_code")
                )
        );
        if (inserted == null) {
            throw new IllegalStateException("Maintenance ticket insert returned no row");
        }
        return inserted;
    }

    @Override
    public int assignTicket(String ticketCode, long assigneeStaffId) {
        return jdbc.update(
                sql.load(EquipmentSqlPaths.ASSIGN_TICKET),
                new MapSqlParameterSource()
                        .addValue("ticketCode", ticketCode, Types.VARCHAR)
                        .addValue("assigneeStaffId", assigneeStaffId, Types.BIGINT)
        );
    }

    @Override
    public int startTicket(String ticketCode) {
        return ticketAction(EquipmentSqlPaths.START_TICKET, ticketCode);
    }

    @Override
    public int waitForCustomer(String ticketCode) {
        return ticketAction(EquipmentSqlPaths.WAIT_FOR_CUSTOMER, ticketCode);
    }

    @Override
    public int resolveTicket(
            String ticketCode,
            String resolution,
            java.math.BigDecimal cost,
            java.time.OffsetDateTime resolvedAt
    ) {
        return jdbc.update(
                sql.load(EquipmentSqlPaths.RESOLVE_TICKET),
                new MapSqlParameterSource()
                        .addValue("ticketCode", ticketCode, Types.VARCHAR)
                        .addValue("resolution", resolution, Types.VARCHAR)
                        .addValue("cost", cost, Types.NUMERIC)
                        .addValue("resolvedAt", resolvedAt, Types.TIMESTAMP_WITH_TIMEZONE)
        );
    }

    @Override
    public int closeTicket(String ticketCode) {
        return ticketAction(EquipmentSqlPaths.CLOSE_TICKET, ticketCode);
    }

    @Override
    public void addHistory(NewMaintenanceHistory history) {
        int rows = jdbc.update(
                sql.load(EquipmentSqlPaths.INSERT_HISTORY),
                new MapSqlParameterSource()
                        .addValue("equipmentId", history.equipmentId(), Types.BIGINT)
                        .addValue("ticketId", history.ticketId(), Types.BIGINT)
                        .addValue("action", history.action(), Types.VARCHAR)
                        .addValue("note", history.note(), Types.VARCHAR)
                        .addValue("cost", history.cost(), Types.NUMERIC)
                        .addValue("performedBy", history.performedBy(), Types.BIGINT)
                        .addValue(
                                "performedAt",
                                history.performedAt(),
                                Types.TIMESTAMP_WITH_TIMEZONE
                        )
        );
        if (rows != 1) {
            throw new IllegalStateException("Maintenance history insert failed");
        }
    }

    private int ticketAction(String path, String ticketCode) {
        return jdbc.update(
                sql.load(path),
                new MapSqlParameterSource("ticketCode", ticketCode)
        );
    }

    private int changeStatus(
            String path,
            String assetCode,
            EquipmentStatus expected,
            EquipmentStatus target
    ) {
        return jdbc.update(
                sql.load(path),
                new MapSqlParameterSource()
                        .addValue("assetCode", assetCode, Types.VARCHAR)
                        .addValue("expected", expected.name(), Types.VARCHAR)
                        .addValue("target", target.name(), Types.VARCHAR)
        );
    }

    private static MapSqlParameterSource assetParameters(NewEquipmentAsset asset) {
        return new MapSqlParameterSource()
                .addValue("name", asset.name(), Types.VARCHAR)
                .addValue("category", asset.category(), Types.VARCHAR)
                .addValue("branchId", asset.branchId(), Types.BIGINT)
                .addValue("roomId", asset.roomId(), Types.BIGINT)
                .addValue("area", asset.area(), Types.VARCHAR)
                .addValue("purchaseDate", asset.purchaseDate(), Types.DATE)
                .addValue("supplier", asset.supplier(), Types.VARCHAR)
                .addValue(
                        "nextMaintenanceDate",
                        asset.nextMaintenanceDate(),
                        Types.DATE
                )
                .addValue("qrCode", asset.qrCode(), Types.VARCHAR);
    }
}
