package com.gym.groupclass.adapter.out.persistence;

final class GroupClassSqlPaths {
    static final String INSERT_TYPE = "sql/groupclass/insert_class_type.sql";
    static final String FIND_TYPE_BY_CODE = "sql/groupclass/find_class_type_by_code.sql";
    static final String SEARCH_TYPES = "sql/groupclass/search_class_types.sql";
    static final String INSERT_SESSION = "sql/groupclass/insert_class_session.sql";
    static final String FIND_SESSION_BY_CODE = "sql/groupclass/find_class_session_by_code.sql";
    static final String LOCK_SESSION_BY_CODE = "sql/groupclass/lock_class_session_by_code.sql";
    static final String INSERT_INCIDENT = "sql/groupclass/insert_class_session_incident.sql";
    static final String FIND_INCIDENT_BY_CODE =
            "sql/groupclass/find_class_session_incident_by_code.sql";
    static final String FIND_INCIDENT_BY_SESSION =
            "sql/groupclass/find_class_session_incident_by_session.sql";
    static final String FIND_INCIDENTS_BY_CODES =
            "sql/groupclass/find_class_session_incidents_by_codes.sql";
    static final String ABORT_SESSION = "sql/groupclass/abort_class_session.sql";
    static final String SEARCH_SESSIONS = "sql/groupclass/search_class_sessions.sql";
    static final String OPEN_SESSION = "sql/groupclass/open_class_session.sql";
    static final String START_SESSION = "sql/groupclass/start_class_session.sql";
    static final String COMPLETE_SESSION = "sql/groupclass/complete_class_session.sql";
    static final String CANCEL_EMPTY_SESSION = "sql/groupclass/cancel_empty_class_session.sql";
    static final String FIND_PASS_BY_CODE = "sql/groupclass/find_class_pass_by_code.sql";
    static final String FIND_PASS_BY_SOURCE_ORDER_ID =
            "sql/groupclass/find_class_pass_by_source_order_id.sql";
    static final String INSERT_PAID_CLASS_PASS =
            "sql/groupclass/insert_paid_class_pass.sql";
    static final String FIND_CLASS_BOOKING_BY_BOOKING_ID =
            "sql/groupclass/find_class_booking_by_booking_id.sql";
    static final String FIND_BOOKING_REFS_BY_BOOKING_IDS =
            "sql/groupclass/find_booking_refs_by_booking_ids.sql";
    static final String FIND_ACTIVE_MEMBER_PASSES =
            "sql/groupclass/find_active_member_passes.sql";
    static final String LIST_CLASS_BOOKINGS_BY_SESSION_ID =
            "sql/groupclass/list_class_bookings_by_session_id.sql";
    static final String EXISTS_UNRESTORED_TRIAL_ENTITLEMENT =
            "sql/groupclass/exists_unrestored_trial_entitlement.sql";
    static final String LOCK_TRIAL_ENTITLEMENT =
            "sql/groupclass/lock_trial_entitlement.sql";
    static final String CONSUME_CLASS_PASS = "sql/groupclass/consume_class_pass.sql";
    static final String INCREMENT_SESSION_BOOKING_COUNT =
            "sql/groupclass/increment_session_booking_count.sql";
    static final String INSERT_CLASS_BOOKING = "sql/groupclass/insert_class_booking.sql";
    static final String CLAIM_ENTITLEMENT_RESTORATION =
            "sql/groupclass/claim_entitlement_restoration.sql";
    static final String RESTORE_CLASS_PASS = "sql/groupclass/restore_class_pass.sql";
    static final String DECREMENT_SESSION_BOOKING_COUNT =
            "sql/groupclass/decrement_session_booking_count.sql";

    private GroupClassSqlPaths() {
    }
}
