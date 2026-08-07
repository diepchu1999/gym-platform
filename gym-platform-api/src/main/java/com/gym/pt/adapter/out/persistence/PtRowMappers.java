package com.gym.pt.adapter.out.persistence;

import com.gym.pt.application.port.out.ReadPtPort;
import com.gym.pt.domain.TrainerProfileStatus;
import com.gym.pt.domain.TrainerTierStatus;
import com.gym.pt.domain.PtSessionPass;
import com.gym.pt.domain.PtSessionPassStatus;
import com.gym.shared.persistence.Rows;
import org.springframework.jdbc.core.RowMapper;

import java.time.LocalTime;

final class PtRowMappers {
    static final RowMapper<ReadPtPort.TrainerProfileSource> TRAINER_PROFILE =
            (rs, rowNum) -> new ReadPtPort.TrainerProfileSource(
                    Rows.longValue(rs, "id"),
                    Rows.string(rs, "code"),
                    Rows.longValue(rs, "staff_id"),
                    Rows.longValue(rs, "branch_id"),
                    Rows.longValue(rs, "trainer_tier_id"),
                    Rows.string(rs, "trainer_tier_code"),
                    Rows.string(rs, "trainer_tier_name"),
                    Rows.string(rs, "specialties"),
                    Rows.bigDecimal(rs, "price_per_session"),
                    Rows.string(rs, "currency"),
                    TrainerProfileStatus.valueOf(Rows.string(rs, "status")),
                    Rows.dateTime(rs, "created_at"),
                    Rows.dateTime(rs, "updated_at")
            );

    static final RowMapper<ReadPtPort.TrainerTierSource> TRAINER_TIER =
            (rs, rowNum) -> new ReadPtPort.TrainerTierSource(
                    Rows.longValue(rs, "id"),
                    Rows.string(rs, "code"),
                    Rows.string(rs, "name"),
                    Rows.string(rs, "description"),
                    TrainerTierStatus.valueOf(Rows.string(rs, "status")),
                    Rows.intValue(rs, "sort_order"),
                    Rows.dateTime(rs, "created_at"),
                    Rows.dateTime(rs, "updated_at")
            );

    static final RowMapper<ReadPtPort.PackagePlanTierSource> PACKAGE_PLAN_TIER =
            (rs, rowNum) -> new ReadPtPort.PackagePlanTierSource(
                    Rows.longValue(rs, "package_plan_id"),
                    Rows.longValue(rs, "trainer_tier_id"),
                    Rows.string(rs, "trainer_tier_code"),
                    Rows.string(rs, "trainer_tier_name"),
                    Rows.dateTime(rs, "created_at"),
                    Rows.dateTime(rs, "updated_at")
            );

    static final RowMapper<PtSessionPass> PT_SESSION_PASS =
            (rs, rowNum) -> new PtSessionPass(
                    Rows.longValue(rs, "id"),
                    Rows.string(rs, "code"),
                    Rows.longValue(rs, "member_id"),
                    Rows.longValue(rs, "trainer_tier_scope_id"),
                    Rows.string(rs, "trainer_tier_code"),
                    Rows.string(rs, "trainer_tier_name"),
                    Rows.intValue(rs, "total_sessions"),
                    Rows.intValue(rs, "remaining_sessions"),
                    Rows.dateTime(rs, "valid_from"),
                    Rows.dateTime(rs, "valid_to"),
                    PtSessionPassStatus.valueOf(Rows.string(rs, "status"))
            );

    static final RowMapper<ReadPtPort.PtSessionPassProvisioningSource>
            PT_SESSION_PASS_PROVISIONING = (rs, rowNum) ->
            new ReadPtPort.PtSessionPassProvisioningSource(
                    Rows.longValue(rs, "id"),
                    Rows.string(rs, "code"),
                    Rows.longValue(rs, "member_id"),
                    Rows.longValue(rs, "trainer_tier_id"),
                    Rows.string(rs, "trainer_tier_code"),
                    Rows.intValue(rs, "total_sessions"),
                    Rows.intValue(rs, "remaining_sessions"),
                    Rows.dateTime(rs, "valid_from"),
                    Rows.dateTime(rs, "valid_to"),
                    Rows.string(rs, "status"),
                    Rows.longValue(rs, "source_order_id")
            );

    static final RowMapper<ReadPtPort.PtBookingSource> PT_BOOKING =
            (rs, rowNum) -> new ReadPtPort.PtBookingSource(
                    Rows.longValue(rs, "id"),
                    Rows.longValue(rs, "booking_id"),
                    Rows.longValue(rs, "trainer_id"),
                    Rows.string(rs, "trainer_code"),
                    Rows.longValue(rs, "trainer_tier_id"),
                    Rows.string(rs, "trainer_tier_code"),
                    Rows.string(rs, "trainer_tier_name"),
                    Rows.longValue(rs, "pt_session_pass_id"),
                    Rows.string(rs, "pt_session_pass_code"),
                    Rows.longValue(rs, "member_id"),
                    Rows.dateTime(rs, "completed_by_trainer_at"),
                    Rows.dateTime(rs, "entitlement_restored_at"),
                    Rows.dateTime(rs, "created_at")
            );

    static final RowMapper<ReadPtPort.TrainerAvailabilitySource> TRAINER_AVAILABILITY =
            (rs, rowNum) -> new ReadPtPort.TrainerAvailabilitySource(
                    Rows.longValue(rs, "id"),
                    Rows.longValue(rs, "trainer_id"),
                    Rows.longValue(rs, "branch_id"),
                    Rows.intValue(rs, "day_of_week"),
                    rs.getObject("start_time", LocalTime.class),
                    rs.getObject("end_time", LocalTime.class)
            );

    private PtRowMappers() {
    }
}
