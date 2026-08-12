package com.gym.pt.adapter.out.persistence;

import com.gym.pt.application.port.out.ReadPtPort;
import com.gym.pt.api.PtBookingEnrichmentRef;
import com.gym.pt.api.MemberPtPassEntitlementRef;
import com.gym.pt.domain.PtSessionPass;
import com.gym.shared.api.PageResponse;
import com.gym.shared.persistence.Rows;
import com.gym.shared.sql.SqlLoader;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Types;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
class PtReadAdapter implements ReadPtPort {
    private final NamedParameterJdbcTemplate jdbc;
    private final SqlLoader sql;

    PtReadAdapter(NamedParameterJdbcTemplate jdbc, SqlLoader sql) {
        this.jdbc = jdbc;
        this.sql = sql;
    }

    @Override
    public Optional<TrainerProfileSource> findTrainerByCode(String code) {
        return findOne(PtSqlPaths.FIND_TRAINER_BY_CODE, "code", code, Types.VARCHAR);
    }

    @Override
    public Optional<TrainerProfileSource> findTrainerByStaffId(long staffId) {
        return findOne(
                PtSqlPaths.FIND_TRAINER_BY_STAFF_ID,
                "staffId",
                staffId,
                Types.BIGINT
        );
    }

    @Override
    public List<TrainerProfileSource> findTrainersByIds(Collection<Long> trainerIds) {
        if (trainerIds == null || trainerIds.isEmpty()) {
            return List.of();
        }
        return jdbc.query(
                sql.load(PtSqlPaths.FIND_TRAINERS_BY_IDS),
                new MapSqlParameterSource("trainerIds", trainerIds),
                PtRowMappers.TRAINER_PROFILE
        );
    }

    @Override
    public Optional<TrainerTierSource> findTierByCode(String code) {
        try {
            return Optional.ofNullable(jdbc.queryForObject(
                    sql.load(PtSqlPaths.FIND_TRAINER_TIER_BY_CODE),
                    new MapSqlParameterSource("code", code),
                    PtRowMappers.TRAINER_TIER
            ));
        } catch (EmptyResultDataAccessException exception) {
            return Optional.empty();
        }
    }

    @Override
    public PageResponse<TrainerTierSource> searchTiers(TierSearchCriteria criteria) {
        List<TierSearchRow> rows = jdbc.query(
                sql.load(PtSqlPaths.SEARCH_TRAINER_TIERS),
                new MapSqlParameterSource()
                        .addValue("keyword", criteria.keyword(), Types.VARCHAR)
                        .addValue(
                                "status",
                                criteria.status() == null ? null : criteria.status().name(),
                                Types.VARCHAR
                        )
                        .addValue("size", criteria.size(), Types.INTEGER)
                        .addValue("offset", (long) criteria.pageIndex() * criteria.size(), Types.BIGINT),
                (rs, rowNum) -> new TierSearchRow(
                        PtRowMappers.TRAINER_TIER.mapRow(rs, rowNum),
                        Rows.longValue(rs, "total_count")
                )
        );
        long total = rows.isEmpty() ? 0 : rows.getFirst().total();
        return PageResponse.ofPageIndex(
                rows.stream().map(TierSearchRow::source).toList(),
                total,
                criteria.pageIndex(),
                criteria.size()
        );
    }

    @Override
    public Optional<PackagePlanTierSource> findPackagePlanTier(long packagePlanId) {
        try {
            return Optional.ofNullable(jdbc.queryForObject(
                    sql.load(PtSqlPaths.FIND_PACKAGE_PLAN_TIER),
                    new MapSqlParameterSource("packagePlanId", packagePlanId),
                    PtRowMappers.PACKAGE_PLAN_TIER
            ));
        } catch (EmptyResultDataAccessException exception) {
            return Optional.empty();
        }
    }

    @Override
    public Optional<PtSessionPass> findSessionPassByCode(String code) {
        try {
            return Optional.ofNullable(jdbc.queryForObject(
                    sql.load(PtSqlPaths.FIND_SESSION_PASS_BY_CODE),
                    new MapSqlParameterSource("code", code),
                    PtRowMappers.PT_SESSION_PASS
            ));
        } catch (EmptyResultDataAccessException exception) {
            return Optional.empty();
        }
    }

    @Override
    public Optional<PtSessionPassProvisioningSource> findSessionPassBySourceOrderId(
            long sourceOrderId
    ) {
        try {
            return Optional.ofNullable(jdbc.queryForObject(
                    sql.load(PtSqlPaths.FIND_SESSION_PASS_BY_SOURCE_ORDER_ID),
                    new MapSqlParameterSource("sourceOrderId", sourceOrderId),
                    PtRowMappers.PT_SESSION_PASS_PROVISIONING
            ));
        } catch (EmptyResultDataAccessException exception) {
            return Optional.empty();
        }
    }

    @Override
    public Optional<PtBookingSource> findPtBookingByBookingId(long bookingId) {
        try {
            return Optional.ofNullable(jdbc.queryForObject(
                    sql.load(PtSqlPaths.FIND_PT_BOOKING_BY_BOOKING_ID),
                    new MapSqlParameterSource("bookingId", bookingId),
                    PtRowMappers.PT_BOOKING
            ));
        } catch (EmptyResultDataAccessException exception) {
            return Optional.empty();
        }
    }

    @Override
    public List<PtBookingEnrichmentRef> findBookingRefsByBookingIds(
            Collection<Long> bookingIds
    ) {
        if (bookingIds == null || bookingIds.isEmpty()) {
            return List.of();
        }
        return jdbc.query(
                sql.load(PtSqlPaths.FIND_BOOKING_REFS_BY_BOOKING_IDS),
                new MapSqlParameterSource("bookingIds", bookingIds),
                (rs, rowNum) -> new PtBookingEnrichmentRef(
                        Rows.longValue(rs, "booking_id"),
                        Rows.string(rs, "trainer_code"),
                        Rows.string(rs, "trainer_tier_code"),
                        Rows.string(rs, "trainer_tier_name")
                )
        );
    }

    @Override
    public List<MemberPtPassEntitlementRef> findActiveMemberPasses(
            long memberId,
            java.time.OffsetDateTime at
    ) {
        return jdbc.query(
                sql.load(PtSqlPaths.FIND_ACTIVE_MEMBER_PASSES),
                new MapSqlParameterSource()
                        .addValue("memberId", memberId, Types.BIGINT)
                        .addValue("at", at, Types.TIMESTAMP_WITH_TIMEZONE),
                (rs, rowNum) -> new MemberPtPassEntitlementRef(
                        Rows.string(rs, "pass_code"),
                        Rows.string(rs, "trainer_tier_code"),
                        Rows.string(rs, "trainer_tier_name"),
                        Rows.intValue(rs, "total_sessions"),
                        Rows.intValue(rs, "remaining_sessions"),
                        Rows.dateTime(rs, "valid_from"),
                        Rows.dateTime(rs, "valid_to"),
                        Rows.string(rs, "status")
                )
        );
    }

    @Override
    public boolean hasCompletedSession(long passId, long trainerId) {
        Boolean result = jdbc.queryForObject(
                sql.load(PtSqlPaths.HAS_COMPLETED_SESSION),
                new MapSqlParameterSource()
                        .addValue("passId", passId, Types.BIGINT)
                        .addValue("trainerId", trainerId, Types.BIGINT),
                Boolean.class
        );
        return Boolean.TRUE.equals(result);
    }

    @Override
    public PageResponse<TrainerProfileSource> searchTrainers(TrainerSearchCriteria criteria) {
        List<TrainerSearchRow> rows = jdbc.query(
                sql.load(PtSqlPaths.SEARCH_TRAINERS),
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
                (rs, rowNum) -> new TrainerSearchRow(
                        PtRowMappers.TRAINER_PROFILE.mapRow(rs, rowNum),
                        Rows.longValue(rs, "total_count")
                )
        );
        long total = rows.isEmpty() ? 0 : rows.getFirst().total();
        return PageResponse.ofPageIndex(
                rows.stream().map(TrainerSearchRow::source).toList(),
                total,
                criteria.pageIndex(),
                criteria.size()
        );
    }

    @Override
    public List<TrainerAvailabilitySource> listAvailability(long trainerId) {
        return jdbc.query(
                sql.load(PtSqlPaths.LIST_TRAINER_AVAILABILITY),
                new MapSqlParameterSource("trainerId", trainerId),
                PtRowMappers.TRAINER_AVAILABILITY
        );
    }

    private Optional<TrainerProfileSource> findOne(
            String path,
            String parameter,
            Object value,
            int sqlType
    ) {
        try {
            return Optional.ofNullable(jdbc.queryForObject(
                    sql.load(path),
                    new MapSqlParameterSource().addValue(parameter, value, sqlType),
                    PtRowMappers.TRAINER_PROFILE
            ));
        } catch (EmptyResultDataAccessException exception) {
            return Optional.empty();
        }
    }

    private record TrainerSearchRow(TrainerProfileSource source, long total) {
    }

    private record TierSearchRow(TrainerTierSource source, long total) {
    }
}
