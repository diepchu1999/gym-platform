package com.gym.massage.adapter.out.persistence;

import com.gym.massage.application.port.out.ReadMassagePort;
import com.gym.massage.domain.MassageRoomStatus;
import com.gym.shared.persistence.Rows;
import org.springframework.jdbc.core.RowMapper;

final class MassageRowMappers {
    static final RowMapper<ReadMassagePort.MassageServiceSource> SERVICE =
            (rs, rowNum) -> new ReadMassagePort.MassageServiceSource(
                    Rows.longValue(rs, "id"),
                    Rows.string(rs, "code"),
                    Rows.string(rs, "name"),
                    Rows.intValue(rs, "internal_duration_minutes"),
                    Rows.bigDecimal(rs, "price"),
                    Rows.string(rs, "currency"),
                    Rows.bool(rs, "active"),
                    Rows.dateTime(rs, "created_at"),
                    Rows.dateTime(rs, "updated_at")
            );

    static final RowMapper<ReadMassagePort.MassageRoomSource> ROOM =
            (rs, rowNum) -> new ReadMassagePort.MassageRoomSource(
                    Rows.longValue(rs, "id"),
                    Rows.string(rs, "code"),
                    Rows.longValue(rs, "branch_id"),
                    Rows.longValue(rs, "room_id"),
                    Rows.string(rs, "name"),
                    MassageRoomStatus.valueOf(Rows.string(rs, "status")),
                    Rows.dateTime(rs, "created_at"),
                    Rows.dateTime(rs, "updated_at")
            );

    static final RowMapper<ReadMassagePort.StaffAvailabilitySource> STAFF_AVAILABILITY =
            (rs, rowNum) -> new ReadMassagePort.StaffAvailabilitySource(
                    Rows.longValue(rs, "id"),
                    Rows.longValue(rs, "staff_id"),
                    Rows.longValue(rs, "branch_id"),
                    Rows.intValue(rs, "day_of_week"),
                    rs.getObject("start_time", java.time.LocalTime.class),
                    rs.getObject("end_time", java.time.LocalTime.class)
            );

    static final RowMapper<ReadMassagePort.WeeklyUsageSource> WEEKLY_USAGE =
            (rs, rowNum) -> new ReadMassagePort.WeeklyUsageSource(
                    Rows.longValue(rs, "id"),
                    Rows.longValue(rs, "member_id"),
                    Rows.localDate(rs, "week_start_date"),
                    Rows.intValue(rs, "total_free_count"),
                    Rows.intValue(rs, "free_used_count")
            );

    static final RowMapper<ReadMassagePort.MassageBookingSource> BOOKING =
            (rs, rowNum) -> new ReadMassagePort.MassageBookingSource(
                    Rows.longValue(rs, "id"),
                    Rows.longValue(rs, "booking_id"),
                    Rows.longValue(rs, "massage_service_id"),
                    Rows.longValue(rs, "massage_room_id"),
                    Rows.longValue(rs, "massage_staff_id"),
                    Rows.bool(rs, "free_quota_used"),
                    Rows.bigDecimal(rs, "paid_amount"),
                    Rows.longOrNull(rs, "weekly_usage_id"),
                    Rows.dateTime(rs, "free_quota_restored_at"),
                    Rows.longOrNull(rs, "payment_order_id"),
                    Rows.longOrNull(rs, "recovery_credit_id"),
                    Rows.longOrNull(rs, "source_vip_membership_id"),
                    Rows.dateTime(rs, "source_vip_valid_to"),
                    Rows.string(rs, "currency"),
                    Rows.dateTime(rs, "created_at")
            );

    private MassageRowMappers() {
    }
}
