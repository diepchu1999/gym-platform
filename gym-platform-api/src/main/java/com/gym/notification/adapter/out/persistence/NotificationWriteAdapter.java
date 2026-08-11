package com.gym.notification.adapter.out.persistence;

import com.gym.notification.application.port.out.WriteNotificationPort;
import com.gym.shared.persistence.Rows;
import com.gym.shared.sql.SqlLoader;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.sql.Types;

@Repository
class NotificationWriteAdapter implements WriteNotificationPort {
    private final NamedParameterJdbcTemplate jdbc;
    private final SqlLoader sql;
    private final ObjectMapper objectMapper;

    NotificationWriteAdapter(
            NamedParameterJdbcTemplate jdbc,
            SqlLoader sql,
            ObjectMapper objectMapper
    ) {
        this.jdbc = jdbc;
        this.sql = sql;
        this.objectMapper = objectMapper;
    }

    @Override
    public InsertedNotification enqueue(NewNotification notification) {
        InsertedNotification inserted = jdbc.queryForObject(
                sql.load(NotificationSqlPaths.INSERT),
                new MapSqlParameterSource()
                        .addValue("branchId", notification.branchId(), Types.BIGINT)
                        .addValue("memberId", notification.memberId(), Types.BIGINT)
                        .addValue("channel", notification.channel().name(), Types.VARCHAR)
                        .addValue("templateCode", notification.templateCode(), Types.VARCHAR)
                        .addValue("payload", serialize(notification), Types.VARCHAR)
                        .addValue(
                                "scheduledAt",
                                notification.scheduledAt(),
                                Types.TIMESTAMP_WITH_TIMEZONE
                        ),
                (rs, rowNum) -> new InsertedNotification(
                        Rows.string(rs, "message_code"),
                        Rows.dateTime(rs, "scheduled_at")
                )
        );
        if (inserted == null) {
            throw new IllegalStateException("Notification enqueue returned no row");
        }
        return inserted;
    }

    @Override
    public int markSent(String notificationCode, java.time.OffsetDateTime sentAt) {
        return jdbc.update(
                sql.load(NotificationSqlPaths.MARK_SENT),
                new MapSqlParameterSource()
                        .addValue("notificationCode", notificationCode, Types.VARCHAR)
                        .addValue("sentAt", sentAt, Types.TIMESTAMP_WITH_TIMEZONE)
        );
    }

    @Override
    public int markFailed(
            String notificationCode,
            String failureReason,
            java.time.OffsetDateTime failedAt
    ) {
        return jdbc.update(
                sql.load(NotificationSqlPaths.MARK_FAILED),
                new MapSqlParameterSource()
                        .addValue("notificationCode", notificationCode, Types.VARCHAR)
                        .addValue("failureReason", failureReason, Types.VARCHAR)
                        .addValue("failedAt", failedAt, Types.TIMESTAMP_WITH_TIMEZONE)
        );
    }

    private String serialize(NewNotification notification) {
        try {
            return objectMapper.writeValueAsString(notification.payload());
        } catch (JacksonException exception) {
            throw new IllegalStateException(
                    "Notification payload could not be serialized",
                    exception
            );
        }
    }
}
