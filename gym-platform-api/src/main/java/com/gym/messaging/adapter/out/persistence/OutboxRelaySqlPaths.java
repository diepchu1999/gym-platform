package com.gym.messaging.adapter.out.persistence;

final class OutboxRelaySqlPaths {
    static final String CLAIM_NEXT = "sql/messaging/claim_next_outbox_event.sql";
    static final String MARK_PUBLISHED = "sql/messaging/mark_outbox_event_published.sql";
    static final String RECORD_FAILURE = "sql/messaging/record_outbox_event_failure.sql";
    static final String CLAIM_PROCESSED = "sql/messaging/claim_processed_event.sql";

    private OutboxRelaySqlPaths() {
    }
}
