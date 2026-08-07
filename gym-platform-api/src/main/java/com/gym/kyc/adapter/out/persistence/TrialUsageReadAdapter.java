package com.gym.kyc.adapter.out.persistence;

import com.gym.kyc.application.port.out.ReadTrialUsagePort;
import com.gym.kyc.domain.TrialUsage;
import com.gym.shared.sql.SqlLoader;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Types;
import java.time.OffsetDateTime;
import java.util.Optional;

@Repository
class TrialUsageReadAdapter implements ReadTrialUsagePort {
    private final NamedParameterJdbcTemplate jdbc;
    private final SqlLoader sql;

    TrialUsageReadAdapter(NamedParameterJdbcTemplate jdbc, SqlLoader sql) {
        this.jdbc = jdbc;
        this.sql = sql;
    }

    @Override
    public Optional<TrialUsage> findByMemberId(long memberId) {
        try {
            TrialUsage trialUsage = jdbc.queryForObject(
                    sql.load(TrialUsageSqlPaths.FIND_BY_MEMBER_ID),
                    new MapSqlParameterSource("memberId", memberId),
                    TrialUsageRowMappers.TRIAL_USAGE
            );
            return Optional.ofNullable(trialUsage);
        } catch (EmptyResultDataAccessException exception) {
            return Optional.empty();
        }
    }

    @Override
    public boolean existsActiveAt(long memberId, OffsetDateTime at) {
        Boolean exists = jdbc.queryForObject(
                sql.load(TrialUsageSqlPaths.EXISTS_ACTIVE_AT),
                new MapSqlParameterSource()
                        .addValue("memberId", memberId, Types.BIGINT)
                        .addValue("at", at, Types.TIMESTAMP_WITH_TIMEZONE),
                Boolean.class
        );
        return Boolean.TRUE.equals(exists);
    }
}
