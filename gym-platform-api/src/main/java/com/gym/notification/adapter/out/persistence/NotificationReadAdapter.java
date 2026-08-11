package com.gym.notification.adapter.out.persistence;

import com.gym.notification.application.port.out.ReadNotificationPort;
import com.gym.shared.api.PageResponse;
import com.gym.shared.persistence.Rows;
import com.gym.shared.sql.SqlLoader;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Types;
import java.util.List;
import java.util.Optional;

@Repository
class NotificationReadAdapter implements ReadNotificationPort {
    private final NamedParameterJdbcTemplate jdbc;
    private final SqlLoader sql;

    NotificationReadAdapter(NamedParameterJdbcTemplate jdbc, SqlLoader sql) {
        this.jdbc = jdbc;
        this.sql = sql;
    }

    @Override
    public Optional<NotificationSource> findByCode(String code) {
        try {
            return Optional.ofNullable(jdbc.queryForObject(
                    sql.load(NotificationSqlPaths.FIND_BY_CODE),
                    new MapSqlParameterSource("notificationCode", code),
                    NotificationRowMappers.NOTIFICATION
            ));
        } catch (EmptyResultDataAccessException exception) {
            return Optional.empty();
        }
    }

    @Override
    public PageResponse<NotificationSource> search(SearchCriteria criteria) {
        List<PageRow<NotificationSource>> rows = jdbc.query(
                sql.load(NotificationSqlPaths.SEARCH),
                new MapSqlParameterSource()
                        .addValue("branchId", criteria.branchId(), Types.BIGINT)
                        .addValue("memberId", criteria.memberId(), Types.BIGINT)
                        .addValue("channel", name(criteria.channel()), Types.VARCHAR)
                        .addValue("status", name(criteria.status()), Types.VARCHAR)
                        .addValue(
                                "scheduledFrom",
                                criteria.scheduledFrom(),
                                Types.TIMESTAMP_WITH_TIMEZONE
                        )
                        .addValue(
                                "scheduledTo",
                                criteria.scheduledTo(),
                                Types.TIMESTAMP_WITH_TIMEZONE
                        )
                        .addValue("limit", criteria.size(), Types.INTEGER)
                        .addValue(
                                "offset",
                                (long) criteria.pageIndex() * criteria.size(),
                                Types.BIGINT
                        ),
                pageMapper(NotificationRowMappers.NOTIFICATION)
        );
        long total = rows.isEmpty() ? 0 : rows.getFirst().total();
        return PageResponse.ofPageIndex(
                rows.stream().map(PageRow::value).toList(),
                total,
                criteria.pageIndex(),
                criteria.size()
        );
    }

    private static String name(Enum<?> value) {
        return value == null ? null : value.name();
    }

    private static <T> RowMapper<PageRow<T>> pageMapper(RowMapper<T> mapper) {
        return (rs, rowNum) -> new PageRow<>(
                mapper.mapRow(rs, rowNum),
                Rows.longValue(rs, "total_count")
        );
    }

    private record PageRow<T>(T value, long total) {
    }
}
