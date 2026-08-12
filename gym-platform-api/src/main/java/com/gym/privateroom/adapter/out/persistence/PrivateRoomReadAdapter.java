package com.gym.privateroom.adapter.out.persistence;

import com.gym.privateroom.application.port.out.ReadPrivateRoomPort;
import com.gym.privateroom.api.PrivateRoomBookingEnrichmentRef;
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
class PrivateRoomReadAdapter implements ReadPrivateRoomPort {
    private final NamedParameterJdbcTemplate jdbc;
    private final SqlLoader sql;

    PrivateRoomReadAdapter(NamedParameterJdbcTemplate jdbc, SqlLoader sql) {
        this.jdbc = jdbc;
        this.sql = sql;
    }

    @Override
    public Optional<PrivateRoomSource> findByCode(String code) {
        return findOne(PrivateRoomSqlPaths.FIND_BY_CODE, "code", code, Types.VARCHAR);
    }

    @Override
    public Optional<PrivateRoomSource> findById(long id) {
        return findOne(PrivateRoomSqlPaths.FIND_BY_ID, "id", id, Types.BIGINT);
    }

    private Optional<PrivateRoomSource> findOne(
            String path,
            String parameter,
            Object value,
            int type
    ) {
        try {
            return Optional.ofNullable(jdbc.queryForObject(
                    sql.load(path),
                    new MapSqlParameterSource().addValue(parameter, value, type),
                    PrivateRoomRowMappers.PRIVATE_ROOM
            ));
        } catch (EmptyResultDataAccessException exception) {
            return Optional.empty();
        }
    }

    @Override
    public PageResponse<PrivateRoomSource> search(SearchCriteria criteria) {
        List<SearchRow> rows = jdbc.query(
                sql.load(PrivateRoomSqlPaths.SEARCH),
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
                (rs, rowNum) -> new SearchRow(
                        PrivateRoomRowMappers.PRIVATE_ROOM.mapRow(rs, rowNum),
                        Rows.longValue(rs, "total_count")
                )
        );
        long total = rows.isEmpty() ? 0 : rows.getFirst().total();
        return PageResponse.ofPageIndex(
                rows.stream().map(SearchRow::source).toList(),
                total,
                criteria.pageIndex(),
                criteria.size()
        );
    }

    @Override
    public Optional<PrivateRoomBookingSource> findBookingByBookingId(long bookingId) {
        try {
            return Optional.ofNullable(jdbc.queryForObject(
                    sql.load(PrivateRoomSqlPaths.FIND_BOOKING_BY_BOOKING_ID),
                    new MapSqlParameterSource("bookingId", bookingId),
                    PrivateRoomRowMappers.PRIVATE_ROOM_BOOKING
            ));
        } catch (EmptyResultDataAccessException exception) {
            return Optional.empty();
        }
    }

    @Override
    public List<PrivateRoomBookingEnrichmentRef> findBookingRefsByBookingIds(
            Collection<Long> bookingIds
    ) {
        if (bookingIds == null || bookingIds.isEmpty()) {
            return List.of();
        }
        return jdbc.query(
                sql.load(PrivateRoomSqlPaths.FIND_BOOKING_REFS_BY_BOOKING_IDS),
                new MapSqlParameterSource("bookingIds", bookingIds),
                (rs, rowNum) -> new PrivateRoomBookingEnrichmentRef(
                        Rows.longValue(rs, "booking_id"),
                        Rows.string(rs, "room_code"),
                        Rows.string(rs, "room_name"),
                        Rows.intValue(rs, "duration_minutes"),
                        Rows.intValue(rs, "quota_minutes"),
                        Rows.intValue(rs, "paid_minutes")
                )
        );
    }

    @Override
    public Optional<QuotaSource> findQuota(long memberId, java.time.LocalDate month) {
        try {
            return Optional.ofNullable(jdbc.queryForObject(
                    sql.load(PrivateRoomSqlPaths.FIND_QUOTA),
                    new MapSqlParameterSource()
                            .addValue("memberId", memberId, Types.BIGINT)
                            .addValue("month", month, Types.DATE),
                    (rs, rowNum) -> new QuotaSource(
                            Rows.intValue(rs, "total_minutes"),
                            Rows.intValue(rs, "used_minutes"),
                            Rows.intValue(rs, "reserved_minutes")
                    )
            ));
        } catch (EmptyResultDataAccessException exception) {
            return Optional.empty();
        }
    }

    @Override
    public Optional<QuotaReservationSource> findReservationByBookingId(long bookingId) {
        try {
            return Optional.ofNullable(jdbc.queryForObject(
                    sql.load(PrivateRoomSqlPaths.FIND_RESERVATION_BY_BOOKING_ID),
                    new MapSqlParameterSource("bookingId", bookingId),
                    PrivateRoomRowMappers.RESERVATION
            ));
        } catch (EmptyResultDataAccessException exception) {
            return Optional.empty();
        }
    }

    private record SearchRow(PrivateRoomSource source, long total) {
    }
}
