package com.gym.massage.adapter.out.persistence;

import com.gym.massage.application.port.out.WriteMassagePort;
import com.gym.massage.domain.MassageAvailabilityWindow;
import com.gym.massage.domain.MassageRoomStatus;
import com.gym.shared.persistence.Rows;
import com.gym.shared.sql.SqlLoader;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.core.namedparam.SqlParameterSource;
import org.springframework.stereotype.Repository;

import java.sql.Types;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

@Repository
class MassageWriteAdapter implements WriteMassagePort {
    private final NamedParameterJdbcTemplate jdbc;
    private final SqlLoader sql;

    MassageWriteAdapter(NamedParameterJdbcTemplate jdbc, SqlLoader sql) {
        this.jdbc = jdbc;
        this.sql = sql;
    }

    @Override
    public InsertedMassageService insertService(NewMassageService service) {
        InsertedMassageService inserted = jdbc.queryForObject(
                sql.load(MassageSqlPaths.INSERT_SERVICE),
                new MapSqlParameterSource()
                        .addValue("name", service.name(), Types.VARCHAR)
                        .addValue("durationMinutes", service.durationMinutes(), Types.INTEGER)
                        .addValue("price", service.price(), Types.NUMERIC)
                        .addValue("currency", service.currency(), Types.VARCHAR),
                (rs, rowNum) -> new InsertedMassageService(
                        Rows.longValue(rs, "id"),
                        Rows.string(rs, "code")
                )
        );
        if (inserted == null) {
            throw new IllegalStateException("Massage service insert did not return a row");
        }
        return inserted;
    }

    @Override
    public int updateService(MassageServiceUpdate service) {
        return jdbc.update(
                sql.load(MassageSqlPaths.UPDATE_SERVICE),
                new MapSqlParameterSource()
                        .addValue("id", service.id(), Types.BIGINT)
                        .addValue("name", service.name(), Types.VARCHAR)
                        .addValue("durationMinutes", service.durationMinutes(), Types.INTEGER)
                        .addValue("price", service.price(), Types.NUMERIC)
                        .addValue("currency", service.currency(), Types.VARCHAR)
                        .addValue("active", service.active(), Types.BOOLEAN)
        );
    }

    @Override
    public InsertedMassageRoom insertRoom(NewMassageRoom room) {
        InsertedMassageRoom inserted = jdbc.queryForObject(
                sql.load(MassageSqlPaths.INSERT_ROOM),
                new MapSqlParameterSource()
                        .addValue("branchId", room.branchId(), Types.BIGINT)
                        .addValue("branchRoomId", room.branchRoomId(), Types.BIGINT)
                        .addValue("name", room.name(), Types.VARCHAR),
                (rs, rowNum) -> new InsertedMassageRoom(
                        Rows.longValue(rs, "id"),
                        Rows.string(rs, "code")
                )
        );
        if (inserted == null) {
            throw new IllegalStateException("Massage room insert did not return a row");
        }
        return inserted;
    }

    @Override
    public int updateRoom(long roomId, String name) {
        return jdbc.update(
                sql.load(MassageSqlPaths.UPDATE_ROOM),
                new MapSqlParameterSource()
                        .addValue("id", roomId, Types.BIGINT)
                        .addValue("name", name, Types.VARCHAR)
        );
    }

    @Override
    public int updateRoomStatus(
            long roomId,
            MassageRoomStatus expected,
            MassageRoomStatus target
    ) {
        return jdbc.update(
                sql.load(MassageSqlPaths.UPDATE_ROOM_STATUS),
                new MapSqlParameterSource()
                        .addValue("id", roomId, Types.BIGINT)
                        .addValue("expected", expected.name(), Types.VARCHAR)
                        .addValue("target", target.name(), Types.VARCHAR)
        );
    }

    @Override
    public Optional<MassageRoomStatus> lockRoom(long roomId) {
        List<MassageRoomStatus> rows = jdbc.query(
                sql.load(MassageSqlPaths.LOCK_ROOM),
                new MapSqlParameterSource("id", roomId),
                (rs, rowNum) -> MassageRoomStatus.valueOf(Rows.string(rs, "status"))
        );
        return rows.stream().findFirst();
    }

    @Override
    public void lockAvailabilitySchedule(long staffId, long branchId) {
        jdbc.query(
                sql.load(MassageSqlPaths.LOCK_AVAILABILITY_SCHEDULE),
                new MapSqlParameterSource(
                        "lockKey",
                        "massage-availability:" + staffId + ":" + branchId
                ),
                (rs, rowNum) -> 1
        );
    }

    @Override
    public void replaceStaffAvailability(
            long staffId,
            long branchId,
            List<MassageAvailabilityWindow> availability
    ) {
        jdbc.update(
                sql.load(MassageSqlPaths.DELETE_STAFF_AVAILABILITY),
                new MapSqlParameterSource()
                        .addValue("staffId", staffId, Types.BIGINT)
                        .addValue("branchId", branchId, Types.BIGINT)
        );
        if (availability.isEmpty()) {
            return;
        }
        SqlParameterSource[] batch = availability.stream()
                .map(window -> new MapSqlParameterSource()
                        .addValue("staffId", staffId, Types.BIGINT)
                        .addValue("branchId", branchId, Types.BIGINT)
                        .addValue("dayOfWeek", window.dayOfWeek(), Types.SMALLINT)
                        .addValue("startTime", window.startTime(), Types.TIME)
                        .addValue("endTime", window.endTime(), Types.TIME))
                .toArray(SqlParameterSource[]::new);
        int[] inserted = jdbc.batchUpdate(
                sql.load(MassageSqlPaths.INSERT_STAFF_AVAILABILITY),
                batch
        );
        for (int rows : inserted) {
            if (rows != 1) {
                throw new IllegalStateException("Massage availability insert failed");
            }
        }
    }

    @Override
    public WeeklyUsageBalance upsertWeeklyUsage(
            long memberId,
            java.time.LocalDate weekStart,
            int totalFreeCount
    ) {
        WeeklyUsageBalance balance = jdbc.queryForObject(
                sql.load(MassageSqlPaths.UPSERT_WEEKLY_USAGE),
                new MapSqlParameterSource()
                        .addValue("memberId", memberId, Types.BIGINT)
                        .addValue("weekStart", weekStart, Types.DATE)
                        .addValue("totalFreeCount", totalFreeCount, Types.INTEGER),
                MassageWriteAdapter::weeklyUsage
        );
        if (balance == null) {
            throw new IllegalStateException("Massage weekly usage upsert returned no row");
        }
        return balance;
    }

    @Override
    public Optional<WeeklyUsageBalance> lockWeeklyUsage(long usageId) {
        return jdbc.query(
                        sql.load(MassageSqlPaths.LOCK_WEEKLY_USAGE),
                        new MapSqlParameterSource("id", usageId),
                        MassageWriteAdapter::weeklyUsage
                )
                .stream()
                .findFirst();
    }

    @Override
    public int consumeFreeQuota(long usageId) {
        return jdbc.update(
                sql.load(MassageSqlPaths.CONSUME_FREE_QUOTA),
                new MapSqlParameterSource("id", usageId)
        );
    }

    @Override
    public Optional<ConsumedRecoveryCredit> consumeRecoveryCredit(
            long memberId,
            long bookingId,
            OffsetDateTime eligibleAt,
            OffsetDateTime consumedAt
    ) {
        return jdbc.query(
                sql.load(MassageSqlPaths.CONSUME_RECOVERY_CREDIT),
                new MapSqlParameterSource()
                        .addValue("memberId", memberId, Types.BIGINT)
                        .addValue("bookingId", bookingId, Types.BIGINT)
                        .addValue("eligibleAt", eligibleAt, Types.TIMESTAMP_WITH_TIMEZONE)
                        .addValue("consumedAt", consumedAt, Types.TIMESTAMP_WITH_TIMEZONE),
                (rs, rowNum) -> new ConsumedRecoveryCredit(
                        Rows.longValue(rs, "id"),
                        Rows.string(rs, "credit_code"),
                        Rows.longValue(rs, "source_vip_membership_id"),
                        Rows.dateTime(rs, "source_vip_valid_to")
                )
        ).stream().findFirst();
    }

    @Override
    public InsertedMassageBooking insertBooking(NewMassageBooking booking) {
        InsertedMassageBooking inserted = jdbc.queryForObject(
                sql.load(MassageSqlPaths.INSERT_BOOKING),
                new MapSqlParameterSource()
                        .addValue("bookingId", booking.bookingId(), Types.BIGINT)
                        .addValue("serviceId", booking.serviceId(), Types.BIGINT)
                        .addValue("roomId", booking.roomId(), Types.BIGINT)
                        .addValue("staffId", booking.massageStaffId(), Types.BIGINT)
                        .addValue("freeQuotaUsed", booking.freeQuotaUsed(), Types.BOOLEAN)
                        .addValue("paidAmount", booking.paidAmount(), Types.NUMERIC)
                        .addValue("weeklyUsageId", booking.weeklyUsageId(), Types.BIGINT)
                        .addValue("recoveryCreditId", booking.recoveryCreditId(), Types.BIGINT)
                        .addValue(
                                "sourceVipMembershipId",
                                booking.sourceVipMembershipId(),
                                Types.BIGINT
                        )
                        .addValue(
                                "sourceVipValidTo",
                                booking.sourceVipValidTo(),
                                Types.TIMESTAMP_WITH_TIMEZONE
                        )
                        .addValue("currency", booking.currency(), Types.VARCHAR),
                (rs, rowNum) -> new InsertedMassageBooking(Rows.longValue(rs, "id"))
        );
        if (inserted == null) {
            throw new IllegalStateException("Massage booking insert returned no row");
        }
        return inserted;
    }

    @Override
    public int claimPaymentOrder(long bookingId, long orderId) {
        return jdbc.update(
                sql.load(MassageSqlPaths.CLAIM_PAYMENT_ORDER),
                new MapSqlParameterSource()
                        .addValue("bookingId", bookingId, Types.BIGINT)
                        .addValue("orderId", orderId, Types.BIGINT)
        );
    }

    @Override
    public QuotaRestoreResult restoreFreeQuota(
            long bookingId,
            java.time.OffsetDateTime restoredAt
    ) {
        QuotaRestoreResult result = jdbc.queryForObject(
                sql.load(MassageSqlPaths.RESTORE_FREE_QUOTA),
                new MapSqlParameterSource()
                        .addValue("bookingId", bookingId, Types.BIGINT)
                        .addValue(
                                "restoredAt",
                                restoredAt,
                                Types.TIMESTAMP_WITH_TIMEZONE
                        ),
                (rs, rowNum) -> new QuotaRestoreResult(
                        Rows.intValue(rs, "claimed_rows"),
                        Rows.intValue(rs, "updated_usages")
                )
        );
        if (result == null) {
            throw new IllegalStateException("Massage quota restoration returned no row");
        }
        return result;
    }

    @Override
    public Optional<GrantedRecoveryCredit> grantRecoveryCredit(
            long bookingId,
            String interruptionCode,
            OffsetDateTime grantedAt,
            OffsetDateTime expiresAt
    ) {
        return jdbc.query(
                sql.load(MassageSqlPaths.GRANT_RECOVERY_CREDIT),
                new MapSqlParameterSource()
                        .addValue("bookingId", bookingId, Types.BIGINT)
                        .addValue("interruptionCode", interruptionCode, Types.VARCHAR)
                        .addValue("grantedAt", grantedAt, Types.TIMESTAMP_WITH_TIMEZONE)
                        .addValue("expiresAt", expiresAt, Types.TIMESTAMP_WITH_TIMEZONE),
                (rs, rowNum) -> new GrantedRecoveryCredit(
                        Rows.longValue(rs, "id"),
                        Rows.string(rs, "credit_code"),
                        Rows.dateTime(rs, "expires_at")
                )
        ).stream().findFirst();
    }

    private static WeeklyUsageBalance weeklyUsage(
            java.sql.ResultSet rs,
            int rowNum
    ) throws java.sql.SQLException {
        return new WeeklyUsageBalance(
                Rows.longValue(rs, "id"),
                Rows.longValue(rs, "member_id"),
                Rows.localDate(rs, "week_start_date"),
                Rows.intValue(rs, "total_free_count"),
                Rows.intValue(rs, "free_used_count")
        );
    }
}
