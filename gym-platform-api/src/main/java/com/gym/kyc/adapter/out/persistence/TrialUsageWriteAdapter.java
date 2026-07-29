package com.gym.kyc.adapter.out.persistence;

import com.gym.kyc.application.port.out.WriteTrialUsagePort;
import com.gym.shared.sql.SqlLoader;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Types;

@Repository
class TrialUsageWriteAdapter implements WriteTrialUsagePort {
    private final NamedParameterJdbcTemplate jdbc;
    private final SqlLoader sql;

    TrialUsageWriteAdapter(NamedParameterJdbcTemplate jdbc, SqlLoader sql) {
        this.jdbc = jdbc;
        this.sql = sql;
    }

    @Override
    public long insert(NewTrialUsage trialUsage) {
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("memberId", trialUsage.memberId(), Types.BIGINT)
                .addValue("identityNumberHash", trialUsage.identityNumberHash(), Types.VARCHAR)
                .addValue("trialStartedAt", trialUsage.trialStartedAt(), Types.TIMESTAMP_WITH_TIMEZONE)
                .addValue("trialEndedAt", trialUsage.trialEndedAt(), Types.TIMESTAMP_WITH_TIMEZONE)
                .addValue("status", trialUsage.status().name(), Types.VARCHAR);

        Long id = jdbc.queryForObject(sql.load(TrialUsageSqlPaths.INSERT), params, Long.class);
        if (id == null) {
            throw new IllegalStateException("Trial usage insert did not return id");
        }
        return id;
    }
}
