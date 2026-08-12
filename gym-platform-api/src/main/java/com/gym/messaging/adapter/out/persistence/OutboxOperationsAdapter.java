package com.gym.messaging.adapter.out.persistence;

import com.gym.messaging.application.port.out.ReadOutboxEventPort;
import com.gym.messaging.application.port.out.RetryOutboxEventPort;
import com.gym.messaging.domain.OutboxEventStatus;
import com.gym.shared.api.PageResponse;
import com.gym.shared.persistence.Rows;
import com.gym.shared.sql.SqlLoader;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
class OutboxOperationsAdapter implements ReadOutboxEventPort, RetryOutboxEventPort {
    private final NamedParameterJdbcTemplate jdbc;
    private final SqlLoader sql;

    OutboxOperationsAdapter(NamedParameterJdbcTemplate jdbc, SqlLoader sql) {
        this.jdbc = jdbc;
        this.sql = sql;
    }

    @Override
    public RelaySummarySource summary(OffsetDateTime now) {
        RelaySummarySource result = jdbc.queryForObject(
                sql.load(OutboxOperationsSqlPaths.SUMMARY),
                new MapSqlParameterSource("now", now),
                (rs, rowNum) -> new RelaySummarySource(
                        Rows.longValue(rs, "pending_count"),
                        Rows.longValue(rs, "due_count"),
                        Rows.longValue(rs, "failed_count"),
                        Rows.longValue(rs, "published_count"),
                        Rows.dateTime(rs, "oldest_pending_at")
                )
        );
        if (result == null) {
            throw new IllegalStateException("Outbox summary returned no row");
        }
        return result;
    }

    @Override
    public Optional<OutboxEventSource> findByEventId(UUID eventId) {
        try {
            return Optional.ofNullable(jdbc.queryForObject(
                    sql.load(OutboxOperationsSqlPaths.FIND_BY_EVENT_ID),
                    new MapSqlParameterSource("eventId", eventId),
                    OutboxOperationsAdapter::mapEvent
            ));
        } catch (EmptyResultDataAccessException exception) {
            return Optional.empty();
        }
    }

    @Override
    public PageResponse<OutboxEventSource> search(SearchCriteria criteria) {
        List<PageRow> rows = jdbc.query(
                sql.load(OutboxOperationsSqlPaths.SEARCH),
                new MapSqlParameterSource()
                        .addValue("status", name(criteria.status()), Types.VARCHAR)
                        .addValue("aggregateType", criteria.aggregateType(), Types.VARCHAR)
                        .addValue("eventType", criteria.eventType(), Types.VARCHAR)
                        .addValue("occurredFrom", criteria.occurredFrom(), Types.TIMESTAMP_WITH_TIMEZONE)
                        .addValue("occurredTo", criteria.occurredTo(), Types.TIMESTAMP_WITH_TIMEZONE)
                        .addValue("limit", criteria.size(), Types.INTEGER)
                        .addValue("offset", (long) criteria.pageIndex() * criteria.size(), Types.BIGINT),
                (rs, rowNum) -> new PageRow(
                        mapEvent(rs, rowNum), Rows.longValue(rs, "total_count")
                )
        );
        long total = rows.isEmpty() ? 0 : rows.getFirst().total();
        return PageResponse.ofPageIndex(
                rows.stream().map(PageRow::source).toList(),
                total, criteria.pageIndex(), criteria.size()
        );
    }

    @Override
    public int retryFailed(UUID eventId, OffsetDateTime nextAttemptAt) {
        return jdbc.update(
                sql.load(OutboxOperationsSqlPaths.RETRY_FAILED),
                new MapSqlParameterSource()
                        .addValue("eventId", eventId, Types.OTHER)
                        .addValue("nextAttemptAt", nextAttemptAt, Types.TIMESTAMP_WITH_TIMEZONE)
        );
    }

    private static OutboxEventSource mapEvent(ResultSet rs, int rowNum) throws SQLException {
        Integer version = Rows.intValue(rs, "event_version");
        if (rs.wasNull()) {
            version = null;
        }
        return new OutboxEventSource(
                Rows.longValue(rs, "id"),
                Rows.uuid(rs, "event_id"),
                Rows.string(rs, "aggregate_type"),
                Rows.longValue(rs, "aggregate_id"),
                Rows.string(rs, "event_type"),
                version,
                OutboxEventStatus.valueOf(Rows.string(rs, "status")),
                Rows.dateTime(rs, "occurred_at"),
                Rows.dateTime(rs, "published_at"),
                Rows.intValue(rs, "retry_count"),
                Rows.dateTime(rs, "next_attempt_at"),
                Rows.dateTime(rs, "last_attempt_at"),
                Rows.dateTime(rs, "failed_at"),
                Rows.string(rs, "last_error"),
                Rows.dateTime(rs, "created_at")
        );
    }

    private static String name(Enum<?> value) {
        return value == null ? null : value.name();
    }

    private record PageRow(OutboxEventSource source, long total) {
    }
}
