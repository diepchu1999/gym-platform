package com.gym.booking.adapter.out.persistence;

import com.gym.booking.application.port.out.WriteBookingInterruptionPort;
import com.gym.booking.domain.BookingResource;
import com.gym.booking.domain.BookingStatus;
import com.gym.shared.sql.SqlLoader;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.sql.Types;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

@Repository
class BookingInterruptionWriteAdapter implements WriteBookingInterruptionPort {
    private final NamedParameterJdbcTemplate jdbc;
    private final SqlLoader sql;
    private final ObjectMapper objectMapper;

    BookingInterruptionWriteAdapter(
            NamedParameterJdbcTemplate jdbc,
            SqlLoader sql,
            ObjectMapper objectMapper
    ) {
        this.jdbc = jdbc;
        this.sql = sql;
        this.objectMapper = objectMapper;
    }

    @Override
    public Optional<GuardedBooking> abort(
            String bookingCode,
            BookingStatus expectedStatus,
            OffsetDateTime interruptedAt
    ) {
        return guardedBooking(
                BookingSqlPaths.ABORT,
                bookingCode,
                expectedStatus,
                interruptedAt
        );
    }

    @Override
    public Optional<GuardedBooking> guardResourceReassignment(
            String bookingCode,
            BookingStatus expectedStatus,
            OffsetDateTime interruptedAt
    ) {
        return guardedBooking(
                BookingSqlPaths.GUARD_RESOURCE_REASSIGNMENT,
                bookingCode,
                expectedStatus,
                interruptedAt
        );
    }

    @Override
    public int releaseActiveResource(
            long bookingId,
            BookingResource resource,
            OffsetDateTime releasedAt
    ) {
        return jdbc.update(
                sql.load(BookingSqlPaths.RELEASE_ACTIVE_RESOURCE),
                new MapSqlParameterSource()
                        .addValue("bookingId", bookingId, Types.BIGINT)
                        .addValue("resourceType", resource.type().name(), Types.VARCHAR)
                        .addValue("resourceId", resource.id(), Types.BIGINT)
                        .addValue("releasedAt", releasedAt, Types.TIMESTAMP_WITH_TIMEZONE)
        );
    }

    @Override
    public InsertedInterruption insert(NewInterruption interruption) {
        BookingResource previous = interruption.previousResource();
        BookingResource replacement = interruption.replacementResource();
        return jdbc.queryForObject(
                sql.load(BookingSqlPaths.INSERT_INTERRUPTION),
                new MapSqlParameterSource()
                        .addValue("bookingId", interruption.bookingId(), Types.BIGINT)
                        .addValue("reason", interruption.reason().name(), Types.VARCHAR)
                        .addValue("resolution", interruption.resolution().name(), Types.VARCHAR)
                        .addValue("approvalStatus", interruption.approvalStatus().name(), Types.VARCHAR)
                        .addValue(
                                "restorationEligible",
                                interruption.restoration().restorationEligible(),
                                Types.BOOLEAN
                        )
                        .addValue(
                                "refundEligible",
                                interruption.restoration().refundEligible(),
                                Types.BOOLEAN
                        )
                        .addValue(
                                "quotaRestorationEligible",
                                interruption.restoration().quotaRestorationEligible(),
                                Types.BOOLEAN
                        )
                        .addValue(
                                "previousResourceType",
                                previous == null ? null : previous.type().name(),
                                Types.VARCHAR
                        )
                        .addValue(
                                "previousResourceId",
                                previous == null ? null : previous.id(),
                                Types.BIGINT
                        )
                        .addValue(
                                "replacementResourceType",
                                replacement == null ? null : replacement.type().name(),
                                Types.VARCHAR
                        )
                        .addValue(
                                "replacementResourceId",
                                replacement == null ? null : replacement.id(),
                                Types.BIGINT
                        )
                        .addValue("createdByStaffId", interruption.createdByStaffId(), Types.BIGINT)
                        .addValue("occurredAt", interruption.occurredAt(), Types.TIMESTAMP_WITH_TIMEZONE)
                        .addValue(
                                "sourceGroupIncidentCode",
                                interruption.sourceGroupIncidentCode(),
                                Types.VARCHAR
                        ),
                (rs, rowNum) -> new InsertedInterruption(
                        rs.getString("interruption_code"),
                        rs.getObject("created_at", OffsetDateTime.class)
                )
        );
    }

    @Override
    public List<GroupInterruptedBooking> abortGroup(
            List<NewGroupInterruption> interruptions,
            String sourceGroupIncidentCode,
            long createdByStaffId,
            OffsetDateTime occurredAt
    ) {
        String input;
        try {
            input = objectMapper.writeValueAsString(interruptions.stream()
                    .map(GroupInterruptionJson::from)
                    .toList());
        } catch (JacksonException exception) {
            throw new IllegalStateException("Could not serialize group interruption input", exception);
        }
        return jdbc.query(
                sql.load(BookingSqlPaths.ABORT_GROUP),
                new MapSqlParameterSource()
                        .addValue("input", input, Types.VARCHAR)
                        .addValue(
                                "sourceGroupIncidentCode",
                                sourceGroupIncidentCode,
                                Types.VARCHAR
                        )
                        .addValue("createdByStaffId", createdByStaffId, Types.BIGINT)
                        .addValue("occurredAt", occurredAt, Types.TIMESTAMP_WITH_TIMEZONE),
                (rs, rowNum) -> new GroupInterruptedBooking(
                        rs.getLong("booking_id"),
                        rs.getString("booking_code"),
                        BookingStatus.valueOf(rs.getString("status")),
                        rs.getString("interruption_code"),
                        rs.getObject("created_at", OffsetDateTime.class)
                )
        );
    }

    @Override
    public int review(
            String interruptionCode,
            String expectedStatus,
            String targetStatus,
            long reviewerStaffId,
            String reason,
            OffsetDateTime reviewedAt
    ) {
        return jdbc.update(
                sql.load(BookingSqlPaths.REVIEW_INTERRUPTION),
                new MapSqlParameterSource()
                        .addValue("interruptionCode", interruptionCode, Types.VARCHAR)
                        .addValue("expectedStatus", expectedStatus, Types.VARCHAR)
                        .addValue("targetStatus", targetStatus, Types.VARCHAR)
                        .addValue("reviewerStaffId", reviewerStaffId, Types.BIGINT)
                        .addValue("reason", reason, Types.VARCHAR)
                        .addValue("reviewedAt", reviewedAt, Types.TIMESTAMP_WITH_TIMEZONE)
        );
    }

    private Optional<GuardedBooking> guardedBooking(
            String sqlPath,
            String bookingCode,
            BookingStatus expectedStatus,
            OffsetDateTime interruptedAt
    ) {
        List<GuardedBooking> rows = jdbc.query(
                sql.load(sqlPath),
                new MapSqlParameterSource()
                        .addValue("bookingCode", bookingCode, Types.VARCHAR)
                        .addValue("expectedStatus", expectedStatus.name(), Types.VARCHAR)
                        .addValue("occurredAt", interruptedAt, Types.TIMESTAMP_WITH_TIMEZONE),
                (rs, rowNum) -> new GuardedBooking(
                        rs.getLong("id"),
                        rs.getString("booking_code"),
                        BookingStatus.valueOf(rs.getString("status"))
                )
        );
        return rows.stream().findFirst();
    }

    private record GroupInterruptionJson(
            long bookingId,
            String bookingCode,
            String expectedStatus,
            String reason,
            String resolution,
            String approvalStatus,
            boolean restorationEligible,
            boolean refundEligible,
            boolean quotaRestorationEligible
    ) {
        private static GroupInterruptionJson from(NewGroupInterruption interruption) {
            return new GroupInterruptionJson(
                    interruption.bookingId(),
                    interruption.bookingCode(),
                    interruption.expectedStatus().name(),
                    interruption.reason().name(),
                    interruption.decision().resolution().name(),
                    interruption.decision().approvalStatus().name(),
                    interruption.decision().restoration().restorationEligible(),
                    interruption.decision().restoration().refundEligible(),
                    interruption.decision().restoration().quotaRestorationEligible()
            );
        }
    }
}
