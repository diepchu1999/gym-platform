package com.gym.booking.adapter.out.persistence;

import com.gym.booking.application.port.out.WriteBookingPort;
import com.gym.booking.domain.BookingPeriod;
import com.gym.booking.domain.BookingResource;
import com.gym.booking.domain.BookingStatus;
import com.gym.shared.sql.SqlLoader;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.core.namedparam.SqlParameterSource;
import org.springframework.stereotype.Repository;

import java.sql.Types;
import java.util.List;
import java.util.Optional;

@Repository
class BookingWriteAdapter implements WriteBookingPort {
    private final NamedParameterJdbcTemplate jdbc;
    private final SqlLoader sql;

    BookingWriteAdapter(NamedParameterJdbcTemplate jdbc, SqlLoader sql) {
        this.jdbc = jdbc;
        this.sql = sql;
    }

    @Override
    public InsertedBooking insert(NewBooking booking) {
        return jdbc.queryForObject(
                sql.load(BookingSqlPaths.INSERT_BOOKING),
                new MapSqlParameterSource()
                        .addValue("bookingType", booking.type().name(), Types.VARCHAR)
                        .addValue("memberId", booking.memberId(), Types.BIGINT)
                        .addValue("branchId", booking.branchId(), Types.BIGINT)
                        .addValue("startTime", booking.period().startTime(), Types.TIMESTAMP_WITH_TIMEZONE)
                        .addValue("endTime", booking.period().endTime(), Types.TIMESTAMP_WITH_TIMEZONE)
                        .addValue("status", booking.status().name(), Types.VARCHAR)
                        .addValue(
                                "paymentStatus",
                                booking.paymentStatus() == null ? null : booking.paymentStatus().name(),
                                Types.VARCHAR
                        )
                        .addValue(
                                "usedQuotaType",
                                booking.usedQuotaType() == null ? null : booking.usedQuotaType().name(),
                                Types.VARCHAR
                        )
                        .addValue("usedQuotaAmount", booking.usedQuotaAmount(), Types.NUMERIC),
                (rs, rowNum) -> new InsertedBooking(
                        rs.getLong("id"),
                        rs.getString("booking_code"),
                        rs.getObject("created_at", java.time.OffsetDateTime.class)
                )
        );
    }

    @Override
    public void insertResourceSlots(
            long bookingId,
            BookingPeriod period,
            List<BookingResource> resources
    ) {
        if (resources.isEmpty()) {
            return;
        }
        SqlParameterSource[] batch = resources.stream()
                .map(resource -> new MapSqlParameterSource()
                        .addValue("bookingId", bookingId, Types.BIGINT)
                        .addValue("resourceType", resource.type().name(), Types.VARCHAR)
                        .addValue("resourceId", resource.id(), Types.BIGINT)
                        .addValue("startTime", period.startTime(), Types.TIMESTAMP_WITH_TIMEZONE)
                        .addValue("endTime", period.endTime(), Types.TIMESTAMP_WITH_TIMEZONE))
                .toArray(SqlParameterSource[]::new);
        int[] inserted = jdbc.batchUpdate(sql.load(BookingSqlPaths.INSERT_RESOURCE_SLOT), batch);
        if (inserted.length != resources.size()) {
            throw new IllegalStateException("Not all booking resource slots were inserted");
        }
    }

    @Override
    public void insertEvent(NewBookingEvent event) {
        jdbc.update(
                sql.load(BookingSqlPaths.INSERT_EVENT),
                new MapSqlParameterSource()
                        .addValue("bookingId", event.bookingId(), Types.BIGINT)
                        .addValue("eventType", event.eventType().name(), Types.VARCHAR)
                        .addValue("actorType", event.actorType().name(), Types.VARCHAR)
                        .addValue("actorId", event.actorId(), Types.BIGINT)
                        .addValue("note", event.note(), Types.VARCHAR)
        );
    }

    @Override
    public void insertHold(NewBookingHold hold) {
        int inserted = jdbc.update(
                sql.load(BookingSqlPaths.INSERT_HOLD),
                new MapSqlParameterSource()
                        .addValue("bookingId", hold.bookingId(), Types.BIGINT)
                        .addValue("expiresAt", hold.expiresAt(), Types.TIMESTAMP_WITH_TIMEZONE)
        );
        if (inserted != 1) {
            throw new IllegalStateException("Booking hold insert did not affect exactly one row");
        }
    }

    @Override
    public int consumeActiveHold(long bookingId, java.time.OffsetDateTime consumedAt) {
        return jdbc.update(
                sql.load(BookingSqlPaths.CONSUME_ACTIVE_HOLD),
                new MapSqlParameterSource()
                        .addValue("bookingId", bookingId, Types.BIGINT)
                        .addValue("consumedAt", consumedAt, Types.TIMESTAMP_WITH_TIMEZONE)
        );
    }

    @Override
    public Optional<ConfirmedBooking> confirmAfterPayment(long bookingId) {
        List<ConfirmedBooking> confirmed = jdbc.query(
                sql.load(BookingSqlPaths.CONFIRM_AFTER_PAYMENT),
                new MapSqlParameterSource("bookingId", bookingId),
                (rs, rowNum) -> new ConfirmedBooking(
                        rs.getLong("id"),
                        rs.getString("booking_code"),
                        BookingStatus.valueOf(rs.getString("status"))
                )
        );
        return confirmed.stream().findFirst();
    }
}
