package com.gym.messaging.adapter.out.persistence;

final class OutboxOperationsSqlPaths {
    static final String SUMMARY = "sql/messaging/summarize_outbox_events.sql";
    static final String FIND_BY_EVENT_ID = "sql/messaging/find_outbox_event_by_event_id.sql";
    static final String SEARCH = "sql/messaging/search_outbox_events.sql";
    static final String RETRY_FAILED = "sql/messaging/retry_failed_outbox_event.sql";

    private OutboxOperationsSqlPaths() {
    }
}
