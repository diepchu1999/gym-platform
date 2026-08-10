package com.gym.privateroom.adapter.out.persistence;

import com.gym.privateroom.application.port.out.WritePrivateRoomPort;
import com.gym.privateroom.domain.PrivateRoomStatus;
import com.gym.shared.persistence.Rows;
import com.gym.shared.sql.SqlLoader;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Types;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

@Repository
class PrivateRoomWriteAdapter implements WritePrivateRoomPort {
    private final NamedParameterJdbcTemplate jdbc;
    private final SqlLoader sql;

    PrivateRoomWriteAdapter(NamedParameterJdbcTemplate jdbc, SqlLoader sql) {
        this.jdbc = jdbc;
        this.sql = sql;
    }

    @Override
    public InsertedPrivateRoom insert(NewPrivateRoom room) {
        InsertedPrivateRoom inserted = jdbc.queryForObject(
                sql.load(PrivateRoomSqlPaths.INSERT),
                new MapSqlParameterSource()
                        .addValue("branchId", room.branchId(), Types.BIGINT)
                        .addValue("branchRoomId", room.branchRoomId(), Types.BIGINT)
                        .addValue("name", room.name(), Types.VARCHAR)
                        .addValue("capacity", room.capacity(), Types.INTEGER)
                        .addValue("hourlyPrice", room.hourlyPrice(), Types.NUMERIC)
                        .addValue("currency", room.currency(), Types.VARCHAR),
                (rs, rowNum) -> new InsertedPrivateRoom(
                        Rows.longValue(rs, "id"),
                        Rows.string(rs, "code")
                )
        );
        if (inserted == null) {
            throw new IllegalStateException("Private-room insert did not return a row");
        }
        return inserted;
    }

    @Override
    public int update(PrivateRoomUpdate room) {
        return jdbc.update(
                sql.load(PrivateRoomSqlPaths.UPDATE),
                new MapSqlParameterSource()
                        .addValue("id", room.id(), Types.BIGINT)
                        .addValue("name", room.name(), Types.VARCHAR)
                        .addValue("capacity", room.capacity(), Types.INTEGER)
                        .addValue("hourlyPrice", room.hourlyPrice(), Types.NUMERIC)
                        .addValue("currency", room.currency(), Types.VARCHAR)
        );
    }

    @Override
    public int updateStatus(
            long id,
            PrivateRoomStatus expected,
            PrivateRoomStatus target
    ) {
        return jdbc.update(
                sql.load(PrivateRoomSqlPaths.UPDATE_STATUS),
                new MapSqlParameterSource()
                        .addValue("id", id, Types.BIGINT)
                        .addValue("expected", expected.name(), Types.VARCHAR)
                        .addValue("target", target.name(), Types.VARCHAR)
        );
    }

    @Override
    public Optional<PrivateRoomStatus> lockRoom(long id) {
        List<PrivateRoomStatus> statuses = jdbc.query(
                sql.load(PrivateRoomSqlPaths.LOCK_ROOM),
                new MapSqlParameterSource("id", id),
                (rs, rowNum) -> PrivateRoomStatus.valueOf(Rows.string(rs, "status"))
        );
        return statuses.stream().findFirst();
    }

    @Override
    public QuotaBalance upsertQuota(long memberId, LocalDate yearMonth, int totalMinutes) {
        QuotaBalance quota = jdbc.queryForObject(
                sql.load(PrivateRoomSqlPaths.UPSERT_QUOTA),
                new MapSqlParameterSource()
                        .addValue("memberId", memberId, Types.BIGINT)
                        .addValue("yearMonth", yearMonth, Types.DATE)
                        .addValue("totalMinutes", totalMinutes, Types.INTEGER),
                PrivateRoomWriteAdapter::mapQuota
        );
        if (quota == null) {
            throw new IllegalStateException("Private-room quota upsert returned no row");
        }
        return quota;
    }

    @Override
    public Optional<QuotaBalance> lockQuota(long quotaId) {
        List<QuotaBalance> quotas = jdbc.query(
                sql.load(PrivateRoomSqlPaths.LOCK_QUOTA),
                new MapSqlParameterSource("quotaId", quotaId),
                PrivateRoomWriteAdapter::mapQuota
        );
        return quotas.stream().findFirst();
    }

    @Override
    public QuotaCleanupResult releaseExpiredReservationsForQuota(
            long quotaId,
            OffsetDateTime releasedAt
    ) {
        return cleanup(
                PrivateRoomSqlPaths.RELEASE_EXPIRED_FOR_QUOTA,
                new MapSqlParameterSource()
                        .addValue("quotaId", quotaId, Types.BIGINT)
                        .addValue("releasedAt", releasedAt, Types.TIMESTAMP_WITH_TIMEZONE)
        );
    }

    @Override
    public QuotaCleanupResult releaseNextExpiredReservationBatch(
            OffsetDateTime releasedAt,
            int batchSize
    ) {
        return cleanup(
                PrivateRoomSqlPaths.RELEASE_EXPIRED_BATCH,
                new MapSqlParameterSource()
                        .addValue("releasedAt", releasedAt, Types.TIMESTAMP_WITH_TIMEZONE)
                        .addValue("batchSize", batchSize, Types.INTEGER)
        );
    }

    @Override
    public int consumeQuota(long quotaId, int minutes) {
        return quotaCounterUpdate(PrivateRoomSqlPaths.CONSUME_QUOTA, quotaId, minutes);
    }

    @Override
    public int reserveQuota(long quotaId, int minutes) {
        return quotaCounterUpdate(PrivateRoomSqlPaths.RESERVE_QUOTA, quotaId, minutes);
    }

    @Override
    public void insertReservation(NewQuotaReservation reservation) {
        jdbc.update(
                sql.load(PrivateRoomSqlPaths.INSERT_RESERVATION),
                new MapSqlParameterSource()
                        .addValue("bookingId", reservation.bookingId(), Types.BIGINT)
                        .addValue("quotaId", reservation.quotaId(), Types.BIGINT)
                        .addValue("reservedMinutes", reservation.reservedMinutes(), Types.INTEGER)
                        .addValue(
                                "expiresAt",
                                reservation.expiresAt(),
                                Types.TIMESTAMP_WITH_TIMEZONE
                        )
        );
    }

    @Override
    public InsertedPrivateRoomBooking insertBooking(NewPrivateRoomBooking booking) {
        InsertedPrivateRoomBooking inserted = jdbc.queryForObject(
                sql.load(PrivateRoomSqlPaths.INSERT_BOOKING),
                new MapSqlParameterSource()
                        .addValue("bookingId", booking.bookingId(), Types.BIGINT)
                        .addValue("privateRoomId", booking.privateRoomId(), Types.BIGINT)
                        .addValue("memberId", booking.memberId(), Types.BIGINT)
                        .addValue("quotaId", booking.quotaId(), Types.BIGINT)
                        .addValue("durationMinutes", booking.durationMinutes(), Types.INTEGER)
                        .addValue("quotaMinutes", booking.quotaMinutes(), Types.INTEGER)
                        .addValue("paidMinutes", booking.paidMinutes(), Types.INTEGER)
                        .addValue("paidAmount", booking.paidAmount(), Types.NUMERIC)
                        .addValue(
                                "hourlyPriceSnapshot",
                                booking.hourlyPriceSnapshot(),
                                Types.NUMERIC
                        )
                        .addValue("currency", booking.currency(), Types.VARCHAR)
                        .addValue(
                                "paymentHoldExpiresAt",
                                booking.paymentHoldExpiresAt(),
                                Types.TIMESTAMP_WITH_TIMEZONE
                        ),
                (rs, rowNum) -> new InsertedPrivateRoomBooking(
                        Rows.longValue(rs, "id")
                )
        );
        if (inserted == null) {
            throw new IllegalStateException("Private-room booking insert returned no row");
        }
        return inserted;
    }

    @Override
    public int claimPaymentOrder(long bookingId, long orderId) {
        return jdbc.update(
                sql.load(PrivateRoomSqlPaths.CLAIM_PAYMENT_ORDER),
                new MapSqlParameterSource()
                        .addValue("bookingId", bookingId, Types.BIGINT)
                        .addValue("orderId", orderId, Types.BIGINT)
        );
    }

    @Override
    public QuotaMoveResult releaseHeldReservation(long bookingId, OffsetDateTime releasedAt) {
        return guardedQuotaMove(
                PrivateRoomSqlPaths.RELEASE_HELD_RESERVATION,
                bookingId,
                "releasedAt",
                releasedAt
        );
    }

    @Override
    public QuotaMoveResult consumeHeldReservation(long bookingId, OffsetDateTime consumedAt) {
        return guardedQuotaMove(
                PrivateRoomSqlPaths.CONSUME_HELD_RESERVATION,
                bookingId,
                "consumedAt",
                consumedAt
        );
    }

    @Override
    public QuotaMoveResult restoreUsedQuota(long bookingId, OffsetDateTime restoredAt) {
        return guardedQuotaMove(
                PrivateRoomSqlPaths.RESTORE_USED_QUOTA,
                bookingId,
                "restoredAt",
                restoredAt
        );
    }

    private int quotaCounterUpdate(String path, long quotaId, int minutes) {
        return jdbc.update(
                sql.load(path),
                new MapSqlParameterSource()
                        .addValue("quotaId", quotaId, Types.BIGINT)
                        .addValue("minutes", minutes, Types.INTEGER)
        );
    }

    private QuotaMoveResult guardedQuotaMove(
            String path,
            long bookingId,
            String timeParameter,
            OffsetDateTime at
    ) {
        QuotaMoveResult result = jdbc.queryForObject(
                sql.load(path),
                new MapSqlParameterSource()
                        .addValue("bookingId", bookingId, Types.BIGINT)
                        .addValue(timeParameter, at, Types.TIMESTAMP_WITH_TIMEZONE),
                (rs, rowNum) -> new QuotaMoveResult(
                        Rows.intValue(rs, "claimed_rows"),
                        Rows.intValue(rs, "updated_quotas")
                )
        );
        if (result == null) {
            throw new IllegalStateException("Guarded quota move returned no summary");
        }
        return result;
    }

    private QuotaCleanupResult cleanup(String path, MapSqlParameterSource parameters) {
        QuotaCleanupResult result = jdbc.queryForObject(
                sql.load(path),
                parameters,
                (rs, rowNum) -> new QuotaCleanupResult(
                        Rows.intValue(rs, "released_reservations"),
                        Rows.intValue(rs, "released_minutes"),
                        Rows.intValue(rs, "affected_quotas"),
                        Rows.intValue(rs, "updated_quotas")
                )
        );
        if (result == null) {
            throw new IllegalStateException("Quota cleanup returned no summary");
        }
        return result;
    }

    private static QuotaBalance mapQuota(java.sql.ResultSet rs, int rowNum)
            throws java.sql.SQLException {
        return new QuotaBalance(
                Rows.longValue(rs, "id"),
                Rows.longValue(rs, "member_id"),
                Rows.localDate(rs, "year_month"),
                Rows.intValue(rs, "total_minutes"),
                Rows.intValue(rs, "used_minutes"),
                Rows.intValue(rs, "reserved_minutes")
        );
    }
}
