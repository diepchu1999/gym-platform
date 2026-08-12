package com.gym.messaging.adapter.out.persistence;

import com.gym.messaging.application.port.out.ProcessedEventPort;
import com.gym.messaging.application.port.out.RelayOutboxEventPort;
import com.gym.shared.persistence.Rows;
import com.gym.shared.sql.SqlLoader;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.sql.Types;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
class OutboxRelayAdapter implements RelayOutboxEventPort, ProcessedEventPort {
    private final NamedParameterJdbcTemplate jdbc;
    private final SqlLoader sql;
    private final ObjectMapper objectMapper;

    OutboxRelayAdapter(
            NamedParameterJdbcTemplate jdbc,
            SqlLoader sql,
            ObjectMapper objectMapper
    ) {
        this.jdbc = jdbc;
        this.sql = sql;
        this.objectMapper = objectMapper;
    }

    @Override
    public Optional<OutboxEventSource> claimNext(OffsetDateTime now) {
        List<OutboxEventSource> rows = jdbc.query(
                sql.load(OutboxRelaySqlPaths.CLAIM_NEXT),
                new MapSqlParameterSource("now", now),
                (rs, rowNum) -> new OutboxEventSource(
                        rs.getObject("event_id", UUID.class),
                        Rows.string(rs, "aggregate_type"),
                        Rows.longValue(rs, "aggregate_id"),
                        Rows.string(rs, "event_type"),
                        parse(Rows.string(rs, "payload")),
                        Rows.dateTime(rs, "occurred_at")
                )
        );
        return rows.stream().findFirst();
    }

    @Override
    public int markPublished(UUID eventId, OffsetDateTime publishedAt) {
        return jdbc.update(
                sql.load(OutboxRelaySqlPaths.MARK_PUBLISHED),
                new MapSqlParameterSource()
                        .addValue("eventId", eventId, Types.OTHER)
                        .addValue("publishedAt", publishedAt, Types.TIMESTAMP_WITH_TIMEZONE)
        );
    }

    @Override
    public Optional<FailureResult> recordFailure(
            UUID eventId,
            OffsetDateTime failedAt,
            String lastError,
            boolean permanent,
            int maxAttempts,
            long initialBackoffSeconds,
            long maxBackoffSeconds
    ) {
        List<FailureResult> rows = jdbc.query(
                sql.load(OutboxRelaySqlPaths.RECORD_FAILURE),
                new MapSqlParameterSource()
                        .addValue("eventId", eventId, Types.OTHER)
                        .addValue("failedAt", failedAt, Types.TIMESTAMP_WITH_TIMEZONE)
                        .addValue("lastError", lastError, Types.VARCHAR)
                        .addValue("permanent", permanent, Types.BOOLEAN)
                        .addValue("maxAttempts", maxAttempts, Types.INTEGER)
                        .addValue("initialBackoffSeconds", initialBackoffSeconds, Types.BIGINT)
                        .addValue("maxBackoffSeconds", maxBackoffSeconds, Types.BIGINT),
                (rs, rowNum) -> new FailureResult(
                        Rows.string(rs, "status"),
                        Rows.intValue(rs, "retry_count"),
                        Rows.dateTime(rs, "next_attempt_at")
                )
        );
        return rows.stream().findFirst();
    }

    @Override
    public boolean claim(String consumerName, UUID eventId, OffsetDateTime processedAt) {
        return !jdbc.query(
                sql.load(OutboxRelaySqlPaths.CLAIM_PROCESSED),
                new MapSqlParameterSource()
                        .addValue("consumerName", consumerName, Types.VARCHAR)
                        .addValue("eventId", eventId, Types.OTHER)
                        .addValue("processedAt", processedAt, Types.TIMESTAMP_WITH_TIMEZONE),
                (rs, rowNum) -> Rows.longValue(rs, "id")
        ).isEmpty();
    }

    private JsonNode parse(String payload) {
        try {
            return objectMapper.readTree(payload);
        } catch (JacksonException exception) {
            throw new IllegalStateException("Stored outbox payload is not valid JSON", exception);
        }
    }
}
