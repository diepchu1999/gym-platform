package com.gym.notification.adapter.out.persistence;

import com.gym.notification.api.NotificationChannel;
import com.gym.notification.api.NotificationStatus;
import com.gym.notification.application.port.out.ReadNotificationPort;
import com.gym.shared.persistence.Rows;
import org.springframework.jdbc.core.RowMapper;

final class NotificationRowMappers {
    static final RowMapper<ReadNotificationPort.NotificationSource> NOTIFICATION =
            (rs, rowNum) -> new ReadNotificationPort.NotificationSource(
                    Rows.longValue(rs, "id"),
                    Rows.string(rs, "message_code"),
                    Rows.longValue(rs, "branch_id"),
                    Rows.longOrNull(rs, "member_id"),
                    NotificationChannel.valueOf(Rows.string(rs, "channel")),
                    Rows.string(rs, "template_code"),
                    Rows.string(rs, "payload"),
                    NotificationStatus.valueOf(Rows.string(rs, "status")),
                    Rows.dateTime(rs, "scheduled_at"),
                    Rows.dateTime(rs, "sent_at"),
                    Rows.dateTime(rs, "failed_at"),
                    Rows.intValue(rs, "retry_count"),
                    Rows.string(rs, "last_error"),
                    Rows.dateTime(rs, "created_at"),
                    Rows.dateTime(rs, "updated_at")
            );

    private NotificationRowMappers() {
    }
}
