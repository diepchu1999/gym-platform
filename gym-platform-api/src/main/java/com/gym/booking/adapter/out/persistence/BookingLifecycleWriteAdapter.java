package com.gym.booking.adapter.out.persistence;

import com.gym.booking.application.port.out.WriteBookingLifecyclePort;
import com.gym.booking.domain.BookingCancellationOrigin;
import com.gym.booking.domain.BookingPeriod;
import com.gym.booking.domain.BookingResource;
import com.gym.booking.domain.BookingStatus;
import com.gym.booking.domain.BookingType;
import com.gym.shared.sql.SqlLoader;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.support.SqlArrayValue;
import org.springframework.stereotype.Repository;

import java.sql.Types;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

@Repository
class BookingLifecycleWriteAdapter implements WriteBookingLifecyclePort {
    private final NamedParameterJdbcTemplate jdbc;
    private final SqlLoader sql;

    BookingLifecycleWriteAdapter(NamedParameterJdbcTemplate jdbc, SqlLoader sql) {
        this.jdbc = jdbc;
        this.sql = sql;
    }

    @Override
    public Optional<TransitionedBooking> markCheckedIn(
            String code,
            BookingStatus expectedStatus
    ) {
        return transition(code, expectedStatus, BookingStatus.CHECKED_IN);
    }

    @Override
    public Optional<TransitionedBooking> markInProgress(String code) {
        return transition(code, BookingStatus.CHECKED_IN, BookingStatus.IN_PROGRESS);
    }

    @Override
    public Optional<TransitionedBooking> markCompleted(String code) {
        return transition(code, BookingStatus.IN_PROGRESS, BookingStatus.COMPLETED);
    }

    @Override
    public int completeCheckedInBatch(
            List<String> bookingCodes,
            BookingType bookingType,
            long staffActorId
    ) {
        if (bookingCodes.isEmpty()) {
            return 0;
        }
        Integer completed = jdbc.queryForObject(
                sql.load(BookingSqlPaths.COMPLETE_CHECKED_IN_BATCH),
                new MapSqlParameterSource()
                        .addValue("bookingCodes", bookingCodes)
                        .addValue("bookingType", bookingType.name(), Types.VARCHAR)
                        .addValue("staffActorId", staffActorId, Types.BIGINT),
                Integer.class
        );
        return completed == null ? 0 : completed;
    }

    @Override
    public Optional<TransitionedBooking> markWaitingForCustomer(
            String code,
            OffsetDateTime deadline
    ) {
        return queryTransition(
                BookingSqlPaths.MARK_WAITING,
                new MapSqlParameterSource()
                        .addValue("bookingCode", code, Types.VARCHAR)
                        .addValue("deadline", deadline, Types.TIMESTAMP_WITH_TIMEZONE)
        );
    }

    @Override
    public Optional<TransitionedBooking> markNoShow(
            String code,
            BookingStatus expectedStatus,
            OffsetDateTime noShowAt,
            OffsetDateTime deadline
    ) {
        return queryTransition(
                BookingSqlPaths.MARK_NO_SHOW,
                new MapSqlParameterSource()
                        .addValue("bookingCode", code, Types.VARCHAR)
                        .addValue("expectedStatus", expectedStatus.name(), Types.VARCHAR)
                        .addValue("noShowAt", noShowAt, Types.TIMESTAMP_WITH_TIMEZONE)
                        .addValue("deadline", deadline, Types.TIMESTAMP_WITH_TIMEZONE)
        );
    }

    @Override
    public Optional<TransitionedBooking> cancel(
            String code,
            BookingStatus expectedStatus,
            BookingCancellationOrigin origin,
            String reason
    ) {
        return queryTransition(
                BookingSqlPaths.CANCEL,
                new MapSqlParameterSource()
                        .addValue("bookingCode", code, Types.VARCHAR)
                        .addValue("expectedStatus", expectedStatus.name(), Types.VARCHAR)
                        .addValue("cancelledBy", origin.name(), Types.VARCHAR)
                        .addValue("reason", reason, Types.VARCHAR)
        );
    }

    @Override
    public int releaseResourceSlots(long bookingId, OffsetDateTime releasedAt) {
        return jdbc.update(
                sql.load(BookingSqlPaths.RELEASE_SLOTS),
                new MapSqlParameterSource()
                        .addValue("bookingId", bookingId, Types.BIGINT)
                        .addValue("releasedAt", releasedAt, Types.TIMESTAMP_WITH_TIMEZONE)
        );
    }

    @Override
    public int releaseHeldHold(long bookingId) {
        return jdbc.update(
                sql.load(BookingSqlPaths.RELEASE_HELD_HOLD),
                new MapSqlParameterSource("bookingId", bookingId)
        );
    }

    @Override
    public List<AutomatedBooking> expireOverlappingHolds(
            BookingPeriod period,
            List<BookingResource> resources,
            OffsetDateTime expiredAt,
            int batchSize
    ) {
        if (resources.isEmpty()) {
            return List.of();
        }
        Object[] resourceTypes = resources.stream()
                .map(resource -> resource.type().name())
                .toArray();
        Object[] resourceIds = resources.stream()
                .map(BookingResource::id)
                .toArray();
        return jdbc.query(
                sql.load(BookingSqlPaths.EXPIRE_OVERLAPPING_HOLDS),
                new MapSqlParameterSource()
                        .addValue("resourceTypes", new SqlArrayValue("varchar", resourceTypes))
                        .addValue("resourceIds", new SqlArrayValue("bigint", resourceIds))
                        .addValue("startTime", period.startTime(), Types.TIMESTAMP_WITH_TIMEZONE)
                        .addValue("endTime", period.endTime(), Types.TIMESTAMP_WITH_TIMEZONE)
                        .addValue("expiredAt", expiredAt, Types.TIMESTAMP_WITH_TIMEZONE)
                        .addValue("batchSize", batchSize, Types.INTEGER),
                BookingRowMappers.AUTOMATED
        );
    }

    @Override
    public List<AutomatedBooking> expireNextHoldBatch(
            OffsetDateTime expiredAt,
            int batchSize
    ) {
        return jdbc.query(
                sql.load(BookingSqlPaths.EXPIRE_NEXT_HOLD_BATCH),
                new MapSqlParameterSource()
                        .addValue("expiredAt", expiredAt, Types.TIMESTAMP_WITH_TIMEZONE)
                        .addValue("batchSize", batchSize, Types.INTEGER),
                BookingRowMappers.AUTOMATED
        );
    }

    @Override
    public List<AutomatedBooking> markNextNoShowBatch(
            OffsetDateTime noShowAt,
            long lateArrivalSeconds,
            int batchSize
    ) {
        return jdbc.query(
                sql.load(BookingSqlPaths.MARK_NEXT_NO_SHOW_BATCH),
                new MapSqlParameterSource()
                        .addValue("noShowAt", noShowAt, Types.TIMESTAMP_WITH_TIMEZONE)
                        .addValue("lateArrivalSeconds", lateArrivalSeconds, Types.BIGINT)
                        .addValue("batchSize", batchSize, Types.INTEGER),
                BookingRowMappers.AUTOMATED
        );
    }

    private Optional<TransitionedBooking> transition(
            String code,
            BookingStatus expectedStatus,
            BookingStatus targetStatus
    ) {
        return queryTransition(
                BookingSqlPaths.TRANSITION_STATUS,
                new MapSqlParameterSource()
                        .addValue("bookingCode", code, Types.VARCHAR)
                        .addValue("expectedStatus", expectedStatus.name(), Types.VARCHAR)
                        .addValue("targetStatus", targetStatus.name(), Types.VARCHAR)
        );
    }

    private Optional<TransitionedBooking> queryTransition(
            String sqlPath,
            MapSqlParameterSource parameters
    ) {
        List<TransitionedBooking> transitioned = jdbc.query(
                sql.load(sqlPath),
                parameters,
                BookingRowMappers.TRANSITIONED
        );
        return transitioned.stream().findFirst();
    }
}
