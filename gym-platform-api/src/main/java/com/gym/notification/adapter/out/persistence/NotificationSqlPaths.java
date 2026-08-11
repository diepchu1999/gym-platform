package com.gym.notification.adapter.out.persistence;

final class NotificationSqlPaths {
    static final String INSERT = "sql/notification/insert_notification.sql";
    static final String FIND_BY_CODE = "sql/notification/find_notification_by_code.sql";
    static final String SEARCH = "sql/notification/search_notifications.sql";
    static final String MARK_SENT = "sql/notification/mark_notification_sent.sql";
    static final String MARK_FAILED = "sql/notification/mark_notification_failed.sql";

    private NotificationSqlPaths() {
    }
}
