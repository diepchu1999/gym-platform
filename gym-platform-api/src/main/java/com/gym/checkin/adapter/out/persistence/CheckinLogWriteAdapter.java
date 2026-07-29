package com.gym.checkin.adapter.out.persistence;

import com.gym.checkin.application.port.out.WriteCheckinLogPort;
import com.gym.shared.sql.SqlLoader;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Types;
import java.util.Optional;

@Repository
class CheckinLogWriteAdapter implements WriteCheckinLogPort {
    private final NamedParameterJdbcTemplate jdbc;
    private final SqlLoader sql;

    CheckinLogWriteAdapter(NamedParameterJdbcTemplate jdbc, SqlLoader sql) {
        this.jdbc = jdbc;
        this.sql = sql;
    }

    @Override
    public Optional<Long> insertAllowed(NewCheckinLog log) {
        Long id = jdbc.query(sql.load(CheckinSqlPaths.INSERT_ALLOWED_CHECKIN_LOG), params(log), rs -> {
            if (!rs.next()) {
                return null;
            }
            return rs.getLong("id");
        });
        return Optional.ofNullable(id);
    }

    @Override
    public void insertDenied(NewCheckinLog log) {
        jdbc.update(sql.load(CheckinSqlPaths.INSERT_DENIED_CHECKIN_LOG), params(log));
    }

    private static MapSqlParameterSource params(NewCheckinLog log) {
        return new MapSqlParameterSource()
                .addValue("memberId", log.memberId(), Types.BIGINT)
                .addValue("branchId", log.branchId(), Types.BIGINT)
                .addValue("membershipId", log.membershipId(), Types.BIGINT)
                .addValue("checkinType", log.type().name(), Types.VARCHAR)
                .addValue("checkinTime", log.checkinTime(), Types.TIMESTAMP_WITH_TIMEZONE)
                .addValue("checkinDate", log.checkinDate(), Types.DATE)
                .addValue("result", log.result().name(), Types.VARCHAR)
                .addValue("deniedReason", log.deniedReason() == null ? null : log.deniedReason().name(), Types.VARCHAR)
                .addValue("deviceId", log.deviceId(), Types.VARCHAR);
    }
}
