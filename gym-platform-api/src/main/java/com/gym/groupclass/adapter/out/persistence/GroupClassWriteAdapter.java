package com.gym.groupclass.adapter.out.persistence;

import com.gym.groupclass.application.port.out.WriteGroupClassPort;
import com.gym.shared.persistence.Rows;
import com.gym.shared.sql.SqlLoader;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Types;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

@Repository
class GroupClassWriteAdapter implements WriteGroupClassPort {
    private final NamedParameterJdbcTemplate jdbc;
    private final SqlLoader sql;

    GroupClassWriteAdapter(NamedParameterJdbcTemplate jdbc, SqlLoader sql) {
        this.jdbc = jdbc;
        this.sql = sql;
    }

    @Override
    public InsertedClassType insertType(NewClassType type) {
        InsertedClassType inserted = jdbc.queryForObject(
                sql.load(GroupClassSqlPaths.INSERT_TYPE),
                new MapSqlParameterSource()
                        .addValue("name", type.name(), Types.VARCHAR)
                        .addValue("description", type.description(), Types.VARCHAR),
                (rs, rowNum) -> new InsertedClassType(
                        Rows.longValue(rs, "id"),
                        Rows.string(rs, "code")
                )
        );
        if (inserted == null) {
            throw new IllegalStateException("Class type insert did not return a row");
        }
        return inserted;
    }

    @Override
    public InsertedClassSession insertSession(NewClassSession session) {
        InsertedClassSession inserted = jdbc.queryForObject(
                sql.load(GroupClassSqlPaths.INSERT_SESSION),
                new MapSqlParameterSource()
                        .addValue("classTypeId", session.classTypeId(), Types.BIGINT)
                        .addValue("branchId", session.branchId(), Types.BIGINT)
                        .addValue("roomId", session.roomId(), Types.BIGINT)
                        .addValue("instructorId", session.instructorId(), Types.BIGINT)
                        .addValue("startTime", session.period().startTime(), Types.TIMESTAMP_WITH_TIMEZONE)
                        .addValue("endTime", session.period().endTime(), Types.TIMESTAMP_WITH_TIMEZONE)
                        .addValue("capacity", session.capacity(), Types.INTEGER),
                (rs, rowNum) -> new InsertedClassSession(
                        Rows.longValue(rs, "id"),
                        Rows.string(rs, "code")
                )
        );
        if (inserted == null) {
            throw new IllegalStateException("Class session insert did not return a row");
        }
        return inserted;
    }

    @Override
    public int openSession(String sessionCode) {
        return updateByCode(GroupClassSqlPaths.OPEN_SESSION, sessionCode);
    }

    @Override
    public int startSession(String sessionCode) {
        return updateByCode(GroupClassSqlPaths.START_SESSION, sessionCode);
    }

    @Override
    public int completeSession(String sessionCode) {
        return updateByCode(GroupClassSqlPaths.COMPLETE_SESSION, sessionCode);
    }

    @Override
    public int cancelEmptySession(String sessionCode) {
        return updateByCode(GroupClassSqlPaths.CANCEL_EMPTY_SESSION, sessionCode);
    }

    @Override
    public Optional<InsertedClassIncident> insertIncident(NewClassIncident incident) {
        return jdbc.query(
                sql.load(GroupClassSqlPaths.INSERT_INCIDENT),
                new MapSqlParameterSource()
                        .addValue("sessionId", incident.classSessionId(), Types.BIGINT)
                        .addValue("branchId", incident.branchId(), Types.BIGINT)
                        .addValue("reason", incident.reason(), Types.VARCHAR)
                        .addValue("staffId", incident.createdByStaffId(), Types.BIGINT)
                        .addValue("occurredAt", incident.occurredAt(), Types.TIMESTAMP_WITH_TIMEZONE),
                (rs, rowNum) -> new InsertedClassIncident(
                        Rows.longValue(rs, "id"),
                        Rows.string(rs, "incident_code")
                )
        ).stream().findFirst();
    }

    @Override
    public int abortSession(String sessionCode) {
        return updateByCode(GroupClassSqlPaths.ABORT_SESSION, sessionCode);
    }

    @Override
    public void lockTrialEntitlement(long memberId) {
        Long lockedMemberId = jdbc.queryForObject(
                sql.load(GroupClassSqlPaths.LOCK_TRIAL_ENTITLEMENT),
                new MapSqlParameterSource("memberId", memberId),
                (rs, rowNum) -> Rows.longValue(rs, "member_id")
        );
        if (lockedMemberId == null || lockedMemberId != memberId) {
            throw new IllegalStateException("Trial entitlement lock was not acquired");
        }
    }

    @Override
    public int consumeClassPass(
            long passId,
            long memberId,
            long classTypeId,
            OffsetDateTime consumedAt
    ) {
        return jdbc.update(
                sql.load(GroupClassSqlPaths.CONSUME_CLASS_PASS),
                new MapSqlParameterSource()
                        .addValue("passId", passId, Types.BIGINT)
                        .addValue("memberId", memberId, Types.BIGINT)
                        .addValue("classTypeId", classTypeId, Types.BIGINT)
                        .addValue("consumedAt", consumedAt, Types.TIMESTAMP_WITH_TIMEZONE)
        );
    }

    @Override
    public int incrementSessionBookingCount(long sessionId) {
        return updateById(GroupClassSqlPaths.INCREMENT_SESSION_BOOKING_COUNT, sessionId);
    }

    @Override
    public InsertedClassBooking insertClassBooking(NewClassBooking booking) {
        InsertedClassBooking inserted = jdbc.queryForObject(
                sql.load(GroupClassSqlPaths.INSERT_CLASS_BOOKING),
                new MapSqlParameterSource()
                        .addValue("bookingId", booking.bookingId(), Types.BIGINT)
                        .addValue("classSessionId", booking.classSessionId(), Types.BIGINT)
                        .addValue("memberId", booking.memberId(), Types.BIGINT)
                        .addValue("classPassId", booking.classPassId(), Types.BIGINT),
                (rs, rowNum) -> new InsertedClassBooking(
                        Rows.longValue(rs, "id"),
                        Rows.dateTime(rs, "created_at")
                )
        );
        if (inserted == null) {
            throw new IllegalStateException("Class booking insert did not return a row");
        }
        return inserted;
    }

    @Override
    public Optional<InsertedClassPass> insertPaidClassPass(NewPaidClassPass classPass) {
        List<InsertedClassPass> inserted = jdbc.query(
                sql.load(GroupClassSqlPaths.INSERT_PAID_CLASS_PASS),
                new MapSqlParameterSource()
                        .addValue("memberId", classPass.memberId(), Types.BIGINT)
                        .addValue("totalSessions", classPass.totalSessions(), Types.INTEGER)
                        .addValue(
                                "validFrom",
                                classPass.validFrom(),
                                Types.TIMESTAMP_WITH_TIMEZONE
                        )
                        .addValue(
                                "validTo",
                                classPass.validTo(),
                                Types.TIMESTAMP_WITH_TIMEZONE
                        )
                        .addValue("sourceOrderId", classPass.sourceOrderId(), Types.BIGINT),
                (rs, rowNum) -> new InsertedClassPass(
                        Rows.longValue(rs, "id"),
                        Rows.string(rs, "code")
                )
        );
        return inserted.stream().findFirst();
    }

    @Override
    public int claimEntitlementRestoration(long bookingId, OffsetDateTime restoredAt) {
        return jdbc.update(
                sql.load(GroupClassSqlPaths.CLAIM_ENTITLEMENT_RESTORATION),
                new MapSqlParameterSource()
                        .addValue("bookingId", bookingId, Types.BIGINT)
                        .addValue("restoredAt", restoredAt, Types.TIMESTAMP_WITH_TIMEZONE)
        );
    }

    @Override
    public int restoreClassPass(long passId, OffsetDateTime restoredAt) {
        return jdbc.update(
                sql.load(GroupClassSqlPaths.RESTORE_CLASS_PASS),
                new MapSqlParameterSource()
                        .addValue("passId", passId, Types.BIGINT)
                        .addValue("restoredAt", restoredAt, Types.TIMESTAMP_WITH_TIMEZONE)
        );
    }

    @Override
    public int decrementSessionBookingCount(long sessionId) {
        return updateById(GroupClassSqlPaths.DECREMENT_SESSION_BOOKING_COUNT, sessionId);
    }

    private int updateByCode(String path, String sessionCode) {
        return jdbc.update(
                sql.load(path),
                new MapSqlParameterSource("sessionCode", sessionCode)
        );
    }

    private int updateById(String path, long sessionId) {
        return jdbc.update(
                sql.load(path),
                new MapSqlParameterSource("sessionId", sessionId)
        );
    }
}
