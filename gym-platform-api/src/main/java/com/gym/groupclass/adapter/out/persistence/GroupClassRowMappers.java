package com.gym.groupclass.adapter.out.persistence;

import com.gym.groupclass.application.port.out.ReadGroupClassPort;
import com.gym.groupclass.domain.ClassPass;
import com.gym.groupclass.domain.ClassPassStatus;
import com.gym.groupclass.domain.ClassSessionStatus;
import com.gym.shared.persistence.Rows;
import org.springframework.jdbc.core.RowMapper;

final class GroupClassRowMappers {
    static final RowMapper<ReadGroupClassPort.ClassTypeSource> CLASS_TYPE =
            (rs, rowNum) -> new ReadGroupClassPort.ClassTypeSource(
                    Rows.longValue(rs, "id"),
                    Rows.string(rs, "code"),
                    Rows.string(rs, "name"),
                    Rows.string(rs, "description"),
                    Rows.dateTime(rs, "created_at"),
                    Rows.dateTime(rs, "updated_at")
            );

    static final RowMapper<ReadGroupClassPort.ClassSessionSource> CLASS_SESSION =
            (rs, rowNum) -> new ReadGroupClassPort.ClassSessionSource(
                    Rows.longValue(rs, "id"),
                    Rows.string(rs, "code"),
                    Rows.longValue(rs, "class_type_id"),
                    Rows.string(rs, "class_type_code"),
                    Rows.string(rs, "class_type_name"),
                    Rows.longValue(rs, "branch_id"),
                    Rows.longValue(rs, "room_id"),
                    Rows.longValue(rs, "instructor_id"),
                    Rows.dateTime(rs, "start_time"),
                    Rows.dateTime(rs, "end_time"),
                    Rows.intValue(rs, "capacity"),
                    Rows.intValue(rs, "booked_count"),
                    ClassSessionStatus.valueOf(Rows.string(rs, "status")),
                    Rows.dateTime(rs, "created_at"),
                    Rows.dateTime(rs, "updated_at")
            );

    static final RowMapper<ClassPass> CLASS_PASS = (rs, rowNum) -> new ClassPass(
            Rows.longValue(rs, "id"),
            Rows.string(rs, "code"),
            Rows.longValue(rs, "member_id"),
            rs.getObject("class_type_scope", Long.class),
            Rows.intValue(rs, "total_sessions"),
            Rows.intValue(rs, "remaining_sessions"),
            Rows.dateTime(rs, "valid_from"),
            Rows.dateTime(rs, "valid_to"),
            ClassPassStatus.valueOf(Rows.string(rs, "status"))
    );

    static final RowMapper<ReadGroupClassPort.ClassPassProvisioningSource>
            CLASS_PASS_PROVISIONING = (rs, rowNum) ->
            new ReadGroupClassPort.ClassPassProvisioningSource(
                    Rows.longValue(rs, "id"),
                    Rows.string(rs, "code"),
                    Rows.longValue(rs, "member_id"),
                    Rows.intValue(rs, "total_sessions"),
                    Rows.intValue(rs, "remaining_sessions"),
                    Rows.dateTime(rs, "valid_from"),
                    Rows.dateTime(rs, "valid_to"),
                    Rows.string(rs, "status"),
                    Rows.longValue(rs, "source_order_id")
            );

    static final RowMapper<ReadGroupClassPort.ClassBookingSource> CLASS_BOOKING =
            (rs, rowNum) -> new ReadGroupClassPort.ClassBookingSource(
                    Rows.longValue(rs, "id"),
                    Rows.longValue(rs, "booking_id"),
                    Rows.longValue(rs, "class_session_id"),
                    Rows.string(rs, "session_code"),
                    Rows.longValue(rs, "member_id"),
                    rs.getObject("class_pass_id", Long.class),
                    Rows.string(rs, "class_pass_code"),
                    Rows.dateTime(rs, "entitlement_restored_at"),
                    Rows.dateTime(rs, "created_at")
            );

    private GroupClassRowMappers() {
    }
}
