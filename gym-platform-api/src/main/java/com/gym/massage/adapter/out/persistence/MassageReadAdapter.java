package com.gym.massage.adapter.out.persistence;

import com.gym.massage.application.port.out.ReadMassagePort;
import com.gym.massage.api.MassageBookingEnrichmentRef;
import com.gym.shared.api.PageResponse;
import com.gym.shared.persistence.Rows;
import com.gym.shared.sql.SqlLoader;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Types;
import java.util.List;
import java.util.Collection;
import java.util.Optional;

@Repository
class MassageReadAdapter implements ReadMassagePort {
    private final NamedParameterJdbcTemplate jdbc;
    private final SqlLoader sql;

    MassageReadAdapter(NamedParameterJdbcTemplate jdbc, SqlLoader sql) {
        this.jdbc = jdbc;
        this.sql = sql;
    }

    @Override
    public Optional<MassageServiceSource> findServiceByCode(String code) {
        try {
            return Optional.ofNullable(jdbc.queryForObject(
                    sql.load(MassageSqlPaths.FIND_SERVICE_BY_CODE),
                    new MapSqlParameterSource("code", code),
                    MassageRowMappers.SERVICE
            ));
        } catch (EmptyResultDataAccessException exception) {
            return Optional.empty();
        }
    }

    @Override
    public Optional<MassageServiceSource> findServiceById(long id) {
        try {
            return Optional.ofNullable(jdbc.queryForObject(
                    sql.load(MassageSqlPaths.FIND_SERVICE_BY_ID),
                    new MapSqlParameterSource("id", id),
                    MassageRowMappers.SERVICE
            ));
        } catch (EmptyResultDataAccessException exception) {
            return Optional.empty();
        }
    }

    @Override
    public PageResponse<MassageServiceSource> searchServices(
            ServiceSearchCriteria criteria
    ) {
        List<ServiceSearchRow> rows = jdbc.query(
                sql.load(MassageSqlPaths.SEARCH_SERVICES),
                new MapSqlParameterSource()
                        .addValue("keyword", criteria.keyword(), Types.VARCHAR)
                        .addValue("active", criteria.active(), Types.BOOLEAN)
                        .addValue("size", criteria.size(), Types.INTEGER)
                        .addValue(
                                "offset",
                                (long) criteria.pageIndex() * criteria.size(),
                                Types.BIGINT
                        ),
                (rs, rowNum) -> new ServiceSearchRow(
                        MassageRowMappers.SERVICE.mapRow(rs, rowNum),
                        Rows.longValue(rs, "total_count")
                )
        );
        long total = rows.isEmpty() ? 0 : rows.getFirst().total();
        return PageResponse.ofPageIndex(
                rows.stream().map(ServiceSearchRow::source).toList(),
                total,
                criteria.pageIndex(),
                criteria.size()
        );
    }

    @Override
    public Optional<MassageRoomSource> findRoomByCode(String code) {
        try {
            return Optional.ofNullable(jdbc.queryForObject(
                    sql.load(MassageSqlPaths.FIND_ROOM_BY_CODE),
                    new MapSqlParameterSource("code", code),
                    MassageRowMappers.ROOM
            ));
        } catch (EmptyResultDataAccessException exception) {
            return Optional.empty();
        }
    }

    @Override
    public Optional<MassageRoomSource> findRoomById(long id) {
        try {
            return Optional.ofNullable(jdbc.queryForObject(
                    sql.load(MassageSqlPaths.FIND_ROOM_BY_ID),
                    new MapSqlParameterSource("id", id),
                    MassageRowMappers.ROOM
            ));
        } catch (EmptyResultDataAccessException exception) {
            return Optional.empty();
        }
    }

    @Override
    public PageResponse<MassageRoomSource> searchRooms(RoomSearchCriteria criteria) {
        List<RoomSearchRow> rows = jdbc.query(
                sql.load(MassageSqlPaths.SEARCH_ROOMS),
                new MapSqlParameterSource()
                        .addValue("branchId", criteria.branchId(), Types.BIGINT)
                        .addValue("keyword", criteria.keyword(), Types.VARCHAR)
                        .addValue(
                                "status",
                                criteria.status() == null ? null : criteria.status().name(),
                                Types.VARCHAR
                        )
                        .addValue("size", criteria.size(), Types.INTEGER)
                        .addValue(
                                "offset",
                                (long) criteria.pageIndex() * criteria.size(),
                                Types.BIGINT
                        ),
                (rs, rowNum) -> new RoomSearchRow(
                        MassageRowMappers.ROOM.mapRow(rs, rowNum),
                        Rows.longValue(rs, "total_count")
                )
        );
        long total = rows.isEmpty() ? 0 : rows.getFirst().total();
        return PageResponse.ofPageIndex(
                rows.stream().map(RoomSearchRow::source).toList(),
                total,
                criteria.pageIndex(),
                criteria.size()
        );
    }

    @Override
    public List<StaffAvailabilitySource> listStaffAvailability(
            long staffId,
            long branchId
    ) {
        return jdbc.query(
                sql.load(MassageSqlPaths.LIST_STAFF_AVAILABILITY),
                new MapSqlParameterSource()
                        .addValue("staffId", staffId, Types.BIGINT)
                        .addValue("branchId", branchId, Types.BIGINT),
                MassageRowMappers.STAFF_AVAILABILITY
        );
    }

    @Override
    public Optional<WeeklyUsageSource> findWeeklyUsage(
            long memberId,
            java.time.LocalDate weekStart
    ) {
        try {
            return Optional.ofNullable(jdbc.queryForObject(
                    sql.load(MassageSqlPaths.FIND_WEEKLY_USAGE),
                    new MapSqlParameterSource()
                            .addValue("memberId", memberId, Types.BIGINT)
                            .addValue("weekStart", weekStart, Types.DATE),
                    MassageRowMappers.WEEKLY_USAGE
            ));
        } catch (EmptyResultDataAccessException exception) {
            return Optional.empty();
        }
    }

    @Override
    public Optional<MassageBookingSource> findBookingByBookingId(long bookingId) {
        try {
            return Optional.ofNullable(jdbc.queryForObject(
                    sql.load(MassageSqlPaths.FIND_BOOKING_BY_BOOKING_ID),
                    new MapSqlParameterSource("bookingId", bookingId),
                    MassageRowMappers.BOOKING
            ));
        } catch (EmptyResultDataAccessException exception) {
            return Optional.empty();
        }
    }

    @Override
    public Optional<RecoveryCreditSource> findRecoveryCreditBySourceBooking(
            long bookingId
    ) {
        return jdbc.query(
                sql.load(MassageSqlPaths.FIND_RECOVERY_CREDIT_BY_SOURCE),
                new MapSqlParameterSource("bookingId", bookingId),
                MassageReadAdapter::recoveryCredit
        ).stream().findFirst();
    }

    @Override
    public boolean existsAvailableRecoveryCredit(
            long memberId,
            java.time.OffsetDateTime at
    ) {
        Boolean exists = jdbc.queryForObject(
                sql.load(MassageSqlPaths.EXISTS_AVAILABLE_RECOVERY_CREDIT),
                new MapSqlParameterSource()
                        .addValue("memberId", memberId, Types.BIGINT)
                        .addValue("at", at, Types.TIMESTAMP_WITH_TIMEZONE),
                Boolean.class
        );
        return Boolean.TRUE.equals(exists);
    }

    @Override
    public List<MassageBookingEnrichmentRef> findBookingRefsByBookingIds(
            Collection<Long> bookingIds
    ) {
        if (bookingIds == null || bookingIds.isEmpty()) {
            return List.of();
        }
        return jdbc.query(
                sql.load(MassageSqlPaths.FIND_BOOKING_REFS_BY_BOOKING_IDS),
                new MapSqlParameterSource("bookingIds", bookingIds),
                (rs, rowNum) -> new MassageBookingEnrichmentRef(
                        Rows.longValue(rs, "booking_id"),
                        Rows.string(rs, "service_code"),
                        Rows.string(rs, "service_name"),
                        Rows.string(rs, "room_code"),
                        Rows.string(rs, "room_name"),
                        Rows.intValue(rs, "duration_minutes"),
                        Rows.bool(rs, "free_quota_used")
                )
        );
    }

    private record ServiceSearchRow(MassageServiceSource source, long total) {
    }

    private record RoomSearchRow(MassageRoomSource source, long total) {
    }

    private static RecoveryCreditSource recoveryCredit(
            java.sql.ResultSet rs,
            int rowNum
    ) throws java.sql.SQLException {
        return new RecoveryCreditSource(
                Rows.longValue(rs, "id"),
                Rows.string(rs, "credit_code"),
                Rows.longValue(rs, "member_id"),
                Rows.longValue(rs, "source_booking_id"),
                Rows.string(rs, "source_interruption_code"),
                Rows.longValue(rs, "source_vip_membership_id"),
                Rows.dateTime(rs, "source_vip_valid_to"),
                Rows.dateTime(rs, "granted_at"),
                Rows.dateTime(rs, "expires_at"),
                Rows.longOrNull(rs, "consumed_by_booking_id"),
                Rows.dateTime(rs, "consumed_at")
        );
    }
}
