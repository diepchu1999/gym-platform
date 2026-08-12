package com.gym.booking.adapter.out.persistence;

import com.gym.booking.api.BookingRef;
import com.gym.booking.api.BookingInterruptionRecoveryRef;
import com.gym.booking.api.MemberBookingRef;
import com.gym.booking.api.GroupInterruptionRecoverySummaryRef;
import com.gym.booking.application.port.out.ReadBookingPort;
import com.gym.booking.domain.Booking;
import com.gym.booking.domain.BookingResourceType;
import com.gym.booking.domain.BookingStatus;
import com.gym.booking.domain.BookingType;
import com.gym.shared.api.PageResponse;
import com.gym.shared.persistence.Rows;
import com.gym.shared.sql.SqlLoader;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Types;
import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
class BookingReadAdapter implements ReadBookingPort {
    private final NamedParameterJdbcTemplate jdbc;
    private final SqlLoader sql;

    BookingReadAdapter(NamedParameterJdbcTemplate jdbc, SqlLoader sql) {
        this.jdbc = jdbc;
        this.sql = sql;
    }

    @Override
    public Optional<Booking> findByCode(String bookingCode) {
        try {
            return Optional.ofNullable(jdbc.queryForObject(
                    sql.load(BookingSqlPaths.FIND_BY_CODE),
                    new MapSqlParameterSource("bookingCode", bookingCode),
                    BookingRowMappers.BOOKING
            ));
        } catch (EmptyResultDataAccessException exception) {
            return Optional.empty();
        }
    }

    @Override
    public Optional<Booking> findById(long bookingId) {
        try {
            return Optional.ofNullable(jdbc.queryForObject(
                    sql.load(BookingSqlPaths.FIND_BY_ID),
                    new MapSqlParameterSource("bookingId", bookingId),
                    BookingRowMappers.BOOKING
            ));
        } catch (EmptyResultDataAccessException exception) {
            return Optional.empty();
        }
    }

    @Override
    public List<BookingRef> findRefsByIds(Collection<Long> bookingIds) {
        if (bookingIds.isEmpty()) {
            return List.of();
        }
        return jdbc.query(
                sql.load(BookingSqlPaths.FIND_REFS_BY_IDS),
                new MapSqlParameterSource("bookingIds", bookingIds),
                BookingRowMappers.BOOKING_REF
        );
    }

    @Override
    public List<Booking> lockByIds(Collection<Long> bookingIds) {
        if (bookingIds.isEmpty()) {
            return List.of();
        }
        return jdbc.query(
                sql.load(BookingSqlPaths.LOCK_BY_IDS),
                new MapSqlParameterSource("bookingIds", bookingIds),
                BookingRowMappers.BOOKING
        );
    }

    @Override
    public Optional<BookingDetailSource> findDetailByCode(String bookingCode) {
        try {
            return Optional.ofNullable(jdbc.queryForObject(
                    sql.load(BookingSqlPaths.FIND_DETAIL_BY_CODE),
                    new MapSqlParameterSource("bookingCode", bookingCode),
                    BookingRowMappers.BOOKING_DETAIL
            ));
        } catch (EmptyResultDataAccessException exception) {
            return Optional.empty();
        }
    }

    @Override
    public Optional<MemberBookingRef> findMemberDetail(long memberId, String bookingCode) {
        try {
            return Optional.ofNullable(jdbc.queryForObject(
                    sql.load(BookingSqlPaths.FIND_MEMBER_DETAIL),
                    new MapSqlParameterSource()
                            .addValue("memberId", memberId, Types.BIGINT)
                            .addValue("bookingCode", bookingCode, Types.VARCHAR),
                    BookingReadAdapter::memberBooking
            ));
        } catch (EmptyResultDataAccessException exception) {
            return Optional.empty();
        }
    }

    @Override
    public PageResponse<MemberBookingRef> findMemberPage(
            long memberId,
            int pageIndex,
            int size
    ) {
        List<MemberBookingRow> rows = jdbc.query(
                sql.load(BookingSqlPaths.FIND_MEMBER_PAGE),
                new MapSqlParameterSource()
                        .addValue("memberId", memberId, Types.BIGINT)
                        .addValue("size", size, Types.INTEGER)
                        .addValue("offset", (long) pageIndex * size, Types.BIGINT),
                (rs, rowNum) -> new MemberBookingRow(
                        memberBooking(rs, rowNum),
                        Rows.longValue(rs, "total_count")
                )
        );
        long total = rows.isEmpty() ? 0 : rows.getFirst().total();
        return PageResponse.ofPageIndex(
                rows.stream().map(MemberBookingRow::booking).toList(),
                total,
                pageIndex,
                size
        );
    }

    @Override
    public PageResponse<BookingListSource> search(SearchCriteria criteria) {
        List<SearchRow> rows = jdbc.query(
                sql.load(BookingSqlPaths.SEARCH),
                listParameters(
                        criteria.branchId(),
                        criteria.memberId(),
                        criteria.bookingType(),
                        criteria.status(),
                        criteria.fromTime(),
                        criteria.toTime(),
                        criteria.resourceType(),
                        criteria.resourceId()
                )
                        .addValue("size", criteria.size(), Types.INTEGER)
                        .addValue(
                                "offset",
                                (long) criteria.pageIndex() * criteria.size(),
                                Types.BIGINT
                        ),
                (rs, rowNum) -> new SearchRow(
                        BookingRowMappers.BOOKING_LIST.mapRow(rs, rowNum),
                        Rows.longValue(rs, "total_count")
                )
        );
        long total = rows.isEmpty() ? 0 : rows.getFirst().total();
        return PageResponse.ofPageIndex(
                rows.stream().map(SearchRow::booking).toList(),
                total,
                criteria.pageIndex(),
                criteria.size()
        );
    }

    @Override
    public List<BookingListSource> calendar(CalendarCriteria criteria) {
        return jdbc.query(
                sql.load(BookingSqlPaths.CALENDAR),
                listParameters(
                        criteria.branchId(),
                        criteria.memberId(),
                        criteria.bookingType(),
                        criteria.status(),
                        criteria.fromTime(),
                        criteria.toTime(),
                        criteria.resourceType(),
                        criteria.resourceId()
                ),
                BookingRowMappers.BOOKING_LIST
        );
    }

    @Override
    public List<ResourceSlotSource> listResourceSlots(Collection<Long> bookingIds) {
        if (bookingIds.isEmpty()) {
            return List.of();
        }
        return jdbc.query(
                sql.load(BookingSqlPaths.LIST_RESOURCE_SLOTS),
                new MapSqlParameterSource("bookingIds", bookingIds),
                BookingRowMappers.RESOURCE_SLOT
        );
    }

    @Override
    public Optional<HoldSource> findHold(long bookingId) {
        try {
            return Optional.ofNullable(jdbc.queryForObject(
                    sql.load(BookingSqlPaths.FIND_HOLD),
                    new MapSqlParameterSource("bookingId", bookingId),
                    BookingRowMappers.HOLD
            ));
        } catch (EmptyResultDataAccessException exception) {
            return Optional.empty();
        }
    }

    @Override
    public List<EventSource> listEvents(long bookingId) {
        return jdbc.query(
                sql.load(BookingSqlPaths.LIST_EVENTS),
                new MapSqlParameterSource("bookingId", bookingId),
                BookingRowMappers.EVENT
        );
    }

    @Override
    public Optional<BookingInterruptionRecoveryRef> findInterruptionByCode(
            String interruptionCode
    ) {
        try {
            return Optional.ofNullable(jdbc.queryForObject(
                    sql.load(BookingSqlPaths.FIND_INTERRUPTION_BY_CODE),
                    new MapSqlParameterSource("interruptionCode", interruptionCode),
                    BookingReadAdapter::interruptionRecovery
            ));
        } catch (EmptyResultDataAccessException exception) {
            return Optional.empty();
        }
    }

    @Override
    public List<BookingInterruptionRecoveryRef> findInterruptionsByGroupIncident(
            String incidentCode
    ) {
        return jdbc.query(
                sql.load(BookingSqlPaths.FIND_INTERRUPTION_BY_GROUP),
                new MapSqlParameterSource("incidentCode", incidentCode),
                BookingReadAdapter::interruptionRecovery
        );
    }

    @Override
    public PageResponse<GroupInterruptionRecoverySummaryRef> findGroupInterruptionPage(
            long branchId,
            String approvalStatus,
            int pageIndex,
            int size
    ) {
        record Row(GroupInterruptionRecoverySummaryRef value, long total) {
        }
        List<Row> rows = jdbc.query(
                sql.load(BookingSqlPaths.FIND_GROUP_INTERRUPTION_PAGE),
                new MapSqlParameterSource()
                        .addValue("branchId", branchId, Types.BIGINT)
                        .addValue("approvalStatus", approvalStatus, Types.VARCHAR)
                        .addValue("size", size, Types.INTEGER)
                        .addValue("offset", (long) pageIndex * size, Types.BIGINT),
                (rs, rowNum) -> new Row(
                        new GroupInterruptionRecoverySummaryRef(
                                Rows.string(rs, "incident_code"),
                                Rows.longValue(rs, "branch_id"),
                                Rows.string(rs, "approval_status"),
                                Rows.intValue(rs, "affected_bookings"),
                                Rows.intValue(rs, "pending_bookings"),
                                Rows.dateTime(rs, "occurred_at")
                        ),
                        Rows.longValue(rs, "total_count")
                )
        );
        long total = rows.isEmpty() ? 0 : rows.getFirst().total();
        return PageResponse.ofPageIndex(
                rows.stream().map(Row::value).toList(),
                total,
                pageIndex,
                size
        );
    }

    @Override
    public PageResponse<BookingInterruptionRecoveryRef> findInterruptionPage(
            long branchId,
            String approvalStatus,
            int pageIndex,
            int size
    ) {
        List<InterruptionRow> rows = jdbc.query(
                sql.load(BookingSqlPaths.FIND_INTERRUPTION_PAGE),
                new MapSqlParameterSource()
                        .addValue("branchId", branchId, Types.BIGINT)
                        .addValue("approvalStatus", approvalStatus, Types.VARCHAR)
                        .addValue("size", size, Types.INTEGER)
                        .addValue("offset", (long) pageIndex * size, Types.BIGINT),
                (rs, rowNum) -> new InterruptionRow(
                        interruptionRecovery(rs, rowNum),
                        Rows.longValue(rs, "total_count")
                )
        );
        long total = rows.isEmpty() ? 0 : rows.getFirst().total();
        return PageResponse.ofPageIndex(
                rows.stream().map(InterruptionRow::interruption).toList(),
                total,
                pageIndex,
                size
        );
    }

    private static MapSqlParameterSource listParameters(
            long branchId,
            Long memberId,
            BookingType bookingType,
            BookingStatus status,
            OffsetDateTime fromTime,
            OffsetDateTime toTime,
            BookingResourceType resourceType,
            Long resourceId
    ) {
        return new MapSqlParameterSource()
                .addValue("branchId", branchId, Types.BIGINT)
                .addValue("memberId", memberId, Types.BIGINT)
                .addValue(
                        "bookingType",
                        bookingType == null ? null : bookingType.name(),
                        Types.VARCHAR
                )
                .addValue("status", status == null ? null : status.name(), Types.VARCHAR)
                .addValue("fromTime", fromTime, Types.TIMESTAMP_WITH_TIMEZONE)
                .addValue("toTime", toTime, Types.TIMESTAMP_WITH_TIMEZONE)
                .addValue(
                        "resourceType",
                        resourceType == null ? null : resourceType.name(),
                        Types.VARCHAR
                )
                .addValue("resourceId", resourceId, Types.BIGINT);
    }

    private record SearchRow(BookingListSource booking, long total) {
    }

    private record MemberBookingRow(MemberBookingRef booking, long total) {
    }

    private record InterruptionRow(
            BookingInterruptionRecoveryRef interruption,
            long total
    ) {
    }

    private static MemberBookingRef memberBooking(java.sql.ResultSet rs, int rowNum)
            throws java.sql.SQLException {
        return new MemberBookingRef(
                Rows.longValue(rs, "id"),
                Rows.string(rs, "booking_code"),
                Rows.string(rs, "booking_type"),
                Rows.longValue(rs, "branch_id"),
                Rows.dateTime(rs, "start_time"),
                Rows.dateTime(rs, "end_time"),
                Rows.string(rs, "status"),
                Rows.string(rs, "payment_status")
        );
    }

    private static BookingInterruptionRecoveryRef interruptionRecovery(
            java.sql.ResultSet rs,
            int rowNum
    ) throws java.sql.SQLException {
        return new BookingInterruptionRecoveryRef(
                Rows.longValue(rs, "id"),
                Rows.string(rs, "interruption_code"),
                Rows.longValue(rs, "booking_id"),
                Rows.string(rs, "booking_code"),
                Rows.string(rs, "booking_type"),
                Rows.longValue(rs, "member_id"),
                Rows.longValue(rs, "branch_id"),
                Rows.string(rs, "reason"),
                Rows.string(rs, "resolution"),
                Rows.string(rs, "approval_status"),
                rs.getBoolean("restoration_eligible"),
                rs.getBoolean("refund_eligible"),
                rs.getBoolean("quota_restoration_eligible"),
                Rows.longValue(rs, "created_by_staff_id"),
                Rows.longOrNull(rs, "reviewed_by_staff_id"),
                Rows.dateTime(rs, "occurred_at"),
                Rows.dateTime(rs, "reviewed_at"),
                Rows.string(rs, "decision_reason"),
                Rows.string(rs, "source_group_incident_code")
        );
    }
}
