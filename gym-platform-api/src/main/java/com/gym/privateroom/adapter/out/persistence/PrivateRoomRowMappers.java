package com.gym.privateroom.adapter.out.persistence;

import com.gym.privateroom.application.port.out.ReadPrivateRoomPort;
import com.gym.privateroom.domain.PrivateRoomStatus;
import com.gym.privateroom.domain.QuotaReservationStatus;
import com.gym.shared.persistence.Rows;
import org.springframework.jdbc.core.RowMapper;

final class PrivateRoomRowMappers {
    static final RowMapper<ReadPrivateRoomPort.PrivateRoomSource> PRIVATE_ROOM =
            (rs, rowNum) -> new ReadPrivateRoomPort.PrivateRoomSource(
                    Rows.longValue(rs, "id"),
                    Rows.string(rs, "code"),
                    Rows.longValue(rs, "branch_id"),
                    Rows.longValue(rs, "room_id"),
                    Rows.string(rs, "name"),
                    rs.getObject("capacity", Integer.class),
                    Rows.bigDecimal(rs, "hourly_price"),
                    Rows.string(rs, "currency"),
                    PrivateRoomStatus.valueOf(Rows.string(rs, "status")),
                    Rows.dateTime(rs, "created_at"),
                    Rows.dateTime(rs, "updated_at")
            );

    static final RowMapper<ReadPrivateRoomPort.PrivateRoomBookingSource> PRIVATE_ROOM_BOOKING =
            (rs, rowNum) -> new ReadPrivateRoomPort.PrivateRoomBookingSource(
                    Rows.longValue(rs, "id"),
                    Rows.longValue(rs, "booking_id"),
                    Rows.longValue(rs, "private_room_id"),
                    Rows.longValue(rs, "member_id"),
                    Rows.longOrNull(rs, "private_room_quota_id"),
                    Rows.intValue(rs, "duration_minutes"),
                    Rows.intValue(rs, "quota_minutes"),
                    Rows.intValue(rs, "paid_minutes"),
                    Rows.bigDecimal(rs, "paid_extra_amount"),
                    Rows.bigDecimal(rs, "hourly_price_snapshot"),
                    Rows.string(rs, "currency"),
                    Rows.dateTime(rs, "payment_hold_expires_at"),
                    Rows.longOrNull(rs, "payment_order_id"),
                    Rows.dateTime(rs, "quota_restored_at"),
                    Rows.dateTime(rs, "created_at")
            );

    static final RowMapper<ReadPrivateRoomPort.QuotaReservationSource> RESERVATION =
            (rs, rowNum) -> new ReadPrivateRoomPort.QuotaReservationSource(
                    Rows.longValue(rs, "id"),
                    Rows.longValue(rs, "booking_id"),
                    Rows.longValue(rs, "quota_id"),
                    Rows.intValue(rs, "reserved_minutes"),
                    Rows.dateTime(rs, "expires_at"),
                    QuotaReservationStatus.valueOf(Rows.string(rs, "status")),
                    Rows.dateTime(rs, "consumed_at"),
                    Rows.dateTime(rs, "released_at")
            );

    private PrivateRoomRowMappers() {
    }
}
