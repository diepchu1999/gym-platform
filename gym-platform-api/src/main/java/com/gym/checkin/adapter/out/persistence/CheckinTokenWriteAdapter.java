package com.gym.checkin.adapter.out.persistence;

import com.gym.checkin.application.port.out.ReadCheckinTokenPort;
import com.gym.checkin.application.port.out.WriteCheckinTokenPort;
import com.gym.checkin.domain.CheckinToken;
import com.gym.shared.sql.SqlLoader;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Types;
import java.time.OffsetDateTime;
import java.util.Optional;

@Repository
class CheckinTokenWriteAdapter implements ReadCheckinTokenPort, WriteCheckinTokenPort {
    private final NamedParameterJdbcTemplate jdbc;
    private final SqlLoader sql;

    CheckinTokenWriteAdapter(NamedParameterJdbcTemplate jdbc, SqlLoader sql) {
        this.jdbc = jdbc;
        this.sql = sql;
    }

    @Override
    public void save(CheckinToken token) {
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("memberId", token.memberId(), Types.BIGINT)
                .addValue("nonce", token.nonce(), Types.VARCHAR)
                .addValue("expiresAt", token.expiresAt(), Types.TIMESTAMP_WITH_TIMEZONE)
                .addValue("status", token.status().name(), Types.VARCHAR);

        jdbc.update(sql.load(CheckinSqlPaths.INSERT_CHECKIN_TOKEN), params);
    }

    @Override
    public Optional<CheckinToken> findByNonce(String nonce) {
        try {
            CheckinToken token = jdbc.queryForObject(
                    sql.load(CheckinSqlPaths.FIND_CHECKIN_TOKEN_BY_NONCE),
                    new MapSqlParameterSource("nonce", nonce),
                    CheckinRowMappers.CHECKIN_TOKEN
            );
            return Optional.ofNullable(token);
        } catch (EmptyResultDataAccessException e) {
            return Optional.empty();
        }
    }

    @Override
    public int consumeActiveNonce(String nonce, OffsetDateTime usedAt) {
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("nonce", nonce, Types.VARCHAR)
                .addValue("usedAt", usedAt, Types.TIMESTAMP_WITH_TIMEZONE);

        return jdbc.update(sql.load(CheckinSqlPaths.CONSUME_ACTIVE_CHECKIN_TOKEN), params);
    }
}
