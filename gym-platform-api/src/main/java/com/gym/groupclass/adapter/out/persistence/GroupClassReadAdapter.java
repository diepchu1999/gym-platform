package com.gym.groupclass.adapter.out.persistence;

import com.gym.groupclass.application.port.out.ReadGroupClassPort;
import com.gym.groupclass.api.GroupClassBookingEnrichmentRef;
import com.gym.groupclass.api.MemberClassPassEntitlementRef;
import com.gym.groupclass.api.GroupClassIncidentRef;
import com.gym.groupclass.domain.ClassPass;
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
class GroupClassReadAdapter implements ReadGroupClassPort {
    private final NamedParameterJdbcTemplate jdbc;
    private final SqlLoader sql;

    GroupClassReadAdapter(NamedParameterJdbcTemplate jdbc, SqlLoader sql) {
        this.jdbc = jdbc;
        this.sql = sql;
    }

    @Override
    public Optional<ClassTypeSource> findTypeByCode(String code) {
        try {
            return Optional.ofNullable(jdbc.queryForObject(
                    sql.load(GroupClassSqlPaths.FIND_TYPE_BY_CODE),
                    new MapSqlParameterSource("code", code),
                    GroupClassRowMappers.CLASS_TYPE
            ));
        } catch (EmptyResultDataAccessException exception) {
            return Optional.empty();
        }
    }

    @Override
    public PageResponse<ClassTypeSource> searchTypes(TypeSearchCriteria criteria) {
        List<TypeSearchRow> rows = jdbc.query(
                sql.load(GroupClassSqlPaths.SEARCH_TYPES),
                new MapSqlParameterSource()
                        .addValue("keyword", criteria.keyword(), Types.VARCHAR)
                        .addValue("size", criteria.size(), Types.INTEGER)
                        .addValue("offset", (long) criteria.pageIndex() * criteria.size(), Types.BIGINT),
                (rs, rowNum) -> new TypeSearchRow(
                        GroupClassRowMappers.CLASS_TYPE.mapRow(rs, rowNum),
                        Rows.longValue(rs, "total_count")
                )
        );
        long total = rows.isEmpty() ? 0 : rows.getFirst().total();
        return PageResponse.ofPageIndex(
                rows.stream().map(TypeSearchRow::source).toList(),
                total,
                criteria.pageIndex(),
                criteria.size()
        );
    }

    @Override
    public Optional<ClassSessionSource> findSessionByCode(String code) {
        try {
            return Optional.ofNullable(jdbc.queryForObject(
                    sql.load(GroupClassSqlPaths.FIND_SESSION_BY_CODE),
                    new MapSqlParameterSource("code", code),
                    GroupClassRowMappers.CLASS_SESSION
            ));
        } catch (EmptyResultDataAccessException exception) {
            return Optional.empty();
        }
    }

    @Override
    public Optional<ClassSessionSource> lockSessionByCode(String code) {
        return jdbc.query(
                sql.load(GroupClassSqlPaths.LOCK_SESSION_BY_CODE),
                new MapSqlParameterSource("code", code),
                GroupClassRowMappers.CLASS_SESSION
        ).stream().findFirst();
    }

    @Override
    public Optional<GroupClassIncidentRef> findIncidentByCode(String code) {
        return incident(GroupClassSqlPaths.FIND_INCIDENT_BY_CODE, "code", code);
    }

    @Override
    public Optional<GroupClassIncidentRef> findIncidentBySessionId(long sessionId) {
        return incident(
                GroupClassSqlPaths.FIND_INCIDENT_BY_SESSION,
                "sessionId",
                sessionId
        );
    }

    @Override
    public List<GroupClassIncidentRef> findIncidentsByCodes(Collection<String> codes) {
        if (codes == null || codes.isEmpty()) {
            return List.of();
        }
        return jdbc.query(
                sql.load(GroupClassSqlPaths.FIND_INCIDENTS_BY_CODES),
                new MapSqlParameterSource("codes", codes),
                GroupClassReadAdapter::incidentRef
        );
    }

    @Override
    public PageResponse<ClassSessionSource> searchSessions(SessionSearchCriteria criteria) {
        List<SessionSearchRow> rows = jdbc.query(
                sql.load(GroupClassSqlPaths.SEARCH_SESSIONS),
                new MapSqlParameterSource()
                        .addValue("branchId", criteria.branchId(), Types.BIGINT)
                        .addValue("classTypeCode", criteria.classTypeCode(), Types.VARCHAR)
                        .addValue(
                                "status",
                                criteria.status() == null ? null : criteria.status().name(),
                                Types.VARCHAR
                        )
                        .addValue("fromTime", criteria.fromTime(), Types.TIMESTAMP_WITH_TIMEZONE)
                        .addValue("toTime", criteria.toTime(), Types.TIMESTAMP_WITH_TIMEZONE)
                        .addValue("size", criteria.size(), Types.INTEGER)
                        .addValue("offset", (long) criteria.pageIndex() * criteria.size(), Types.BIGINT),
                (rs, rowNum) -> new SessionSearchRow(
                        GroupClassRowMappers.CLASS_SESSION.mapRow(rs, rowNum),
                        Rows.longValue(rs, "total_count")
                )
        );
        long total = rows.isEmpty() ? 0 : rows.getFirst().total();
        return PageResponse.ofPageIndex(
                rows.stream().map(SessionSearchRow::source).toList(),
                total,
                criteria.pageIndex(),
                criteria.size()
        );
    }

    @Override
    public Optional<ClassPass> findPassByCode(String code) {
        try {
            return Optional.ofNullable(jdbc.queryForObject(
                    sql.load(GroupClassSqlPaths.FIND_PASS_BY_CODE),
                    new MapSqlParameterSource("code", code),
                    GroupClassRowMappers.CLASS_PASS
            ));
        } catch (EmptyResultDataAccessException exception) {
            return Optional.empty();
        }
    }

    @Override
    public Optional<ClassPassProvisioningSource> findPassBySourceOrderId(long sourceOrderId) {
        try {
            return Optional.ofNullable(jdbc.queryForObject(
                    sql.load(GroupClassSqlPaths.FIND_PASS_BY_SOURCE_ORDER_ID),
                    new MapSqlParameterSource("sourceOrderId", sourceOrderId),
                    GroupClassRowMappers.CLASS_PASS_PROVISIONING
            ));
        } catch (EmptyResultDataAccessException exception) {
            return Optional.empty();
        }
    }

    @Override
    public Optional<ClassBookingSource> findClassBookingByBookingId(long bookingId) {
        try {
            return Optional.ofNullable(jdbc.queryForObject(
                    sql.load(GroupClassSqlPaths.FIND_CLASS_BOOKING_BY_BOOKING_ID),
                    new MapSqlParameterSource("bookingId", bookingId),
                    GroupClassRowMappers.CLASS_BOOKING
            ));
        } catch (EmptyResultDataAccessException exception) {
            return Optional.empty();
        }
    }

    @Override
    public List<GroupClassBookingEnrichmentRef> findBookingRefsByBookingIds(
            Collection<Long> bookingIds
    ) {
        if (bookingIds == null || bookingIds.isEmpty()) {
            return List.of();
        }
        return jdbc.query(
                sql.load(GroupClassSqlPaths.FIND_BOOKING_REFS_BY_BOOKING_IDS),
                new MapSqlParameterSource("bookingIds", bookingIds),
                (rs, rowNum) -> new GroupClassBookingEnrichmentRef(
                        Rows.longValue(rs, "booking_id"),
                        Rows.string(rs, "session_code"),
                        Rows.string(rs, "class_type_code"),
                        Rows.string(rs, "class_type_name")
                )
        );
    }

    @Override
    public List<MemberClassPassEntitlementRef> findActiveMemberPasses(
            long memberId,
            OffsetDateTime at
    ) {
        return jdbc.query(
                sql.load(GroupClassSqlPaths.FIND_ACTIVE_MEMBER_PASSES),
                new MapSqlParameterSource()
                        .addValue("memberId", memberId, Types.BIGINT)
                        .addValue("at", at, Types.TIMESTAMP_WITH_TIMEZONE),
                (rs, rowNum) -> new MemberClassPassEntitlementRef(
                        Rows.string(rs, "pass_code"),
                        Rows.string(rs, "class_type_code"),
                        Rows.string(rs, "class_type_name"),
                        Rows.intValue(rs, "total_sessions"),
                        Rows.intValue(rs, "remaining_sessions"),
                        Rows.dateTime(rs, "valid_from"),
                        Rows.dateTime(rs, "valid_to"),
                        Rows.string(rs, "status")
                )
        );
    }

    @Override
    public List<ClassBookingSource> listClassBookingsBySessionId(long sessionId) {
        return jdbc.query(
                sql.load(GroupClassSqlPaths.LIST_CLASS_BOOKINGS_BY_SESSION_ID),
                new MapSqlParameterSource("sessionId", sessionId),
                GroupClassRowMappers.CLASS_BOOKING
        );
    }

    @Override
    public boolean existsUnrestoredTrialEntitlement(long memberId) {
        Boolean exists = jdbc.queryForObject(
                sql.load(GroupClassSqlPaths.EXISTS_UNRESTORED_TRIAL_ENTITLEMENT),
                new MapSqlParameterSource("memberId", memberId),
                Boolean.class
        );
        return Boolean.TRUE.equals(exists);
    }

    private Optional<GroupClassIncidentRef> incident(
            String path,
            String parameter,
            Object value
    ) {
        return jdbc.query(
                sql.load(path),
                new MapSqlParameterSource(parameter, value),
                GroupClassReadAdapter::incidentRef
        ).stream().findFirst();
    }

    private static GroupClassIncidentRef incidentRef(
            java.sql.ResultSet rs,
            int rowNum
    ) throws java.sql.SQLException {
        return new GroupClassIncidentRef(
                Rows.longValue(rs, "id"),
                Rows.string(rs, "incident_code"),
                Rows.longValue(rs, "class_session_id"),
                Rows.string(rs, "session_code"),
                Rows.longValue(rs, "branch_id"),
                Rows.string(rs, "reason"),
                Rows.longValue(rs, "created_by_staff_id"),
                Rows.dateTime(rs, "occurred_at")
        );
    }

    private record TypeSearchRow(ClassTypeSource source, long total) {
    }

    private record SessionSearchRow(ClassSessionSource source, long total) {
    }
}
