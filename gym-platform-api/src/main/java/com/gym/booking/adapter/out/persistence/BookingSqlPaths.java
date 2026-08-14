package com.gym.booking.adapter.out.persistence;

final class BookingSqlPaths {
    static final String FIND_BY_CODE = "sql/booking/find_booking_by_code.sql";
    static final String FIND_BY_ID = "sql/booking/find_booking_by_id.sql";
    static final String FIND_REFS_BY_IDS = "sql/booking/find_booking_refs_by_ids.sql";
    static final String FIND_DETAIL_BY_CODE = "sql/booking/find_booking_detail_by_code.sql";
    static final String FIND_MEMBER_DETAIL = "sql/booking/find_member_booking_detail.sql";
    static final String FIND_MEMBER_PAGE = "sql/booking/find_member_booking_page.sql";
    static final String SEARCH = "sql/booking/search_bookings.sql";
    static final String CALENDAR = "sql/booking/get_booking_calendar.sql";
    static final String LIST_RESOURCE_SLOTS = "sql/booking/list_booking_resource_slots.sql";
    static final String FIND_HOLD = "sql/booking/find_booking_hold.sql";
    static final String LIST_EVENTS = "sql/booking/list_booking_events.sql";
    static final String INSERT_BOOKING = "sql/booking/insert_booking.sql";
    static final String INSERT_RESOURCE_SLOT = "sql/booking/insert_resource_slot.sql";
    static final String INSERT_EVENT = "sql/booking/insert_booking_event.sql";
    static final String INSERT_HOLD = "sql/booking/insert_booking_hold.sql";
    static final String CONSUME_ACTIVE_HOLD = "sql/booking/consume_active_booking_hold.sql";
    static final String CONFIRM_AFTER_PAYMENT = "sql/booking/confirm_booking_after_payment.sql";
    static final String TRANSITION_STATUS = "sql/booking/transition_booking_status.sql";
    static final String COMPLETE_CHECKED_IN_BATCH =
            "sql/booking/complete_checked_in_booking_batch.sql";
    static final String MARK_WAITING = "sql/booking/mark_booking_waiting.sql";
    static final String MARK_NO_SHOW = "sql/booking/mark_booking_no_show.sql";
    static final String CANCEL = "sql/booking/cancel_booking.sql";
    static final String RELEASE_SLOTS = "sql/booking/release_booking_resource_slots.sql";
    static final String RELEASE_HELD_HOLD = "sql/booking/release_held_booking_hold.sql";
    static final String EXPIRE_OVERLAPPING_HOLDS =
            "sql/booking/expire_overlapping_booking_holds.sql";
    static final String EXPIRE_NEXT_HOLD_BATCH =
            "sql/booking/expire_next_booking_hold_batch.sql";
    static final String MARK_NEXT_NO_SHOW_BATCH =
            "sql/booking/mark_next_booking_no_show_batch.sql";
    static final String ABORT = "sql/booking/abort_booking.sql";
    static final String GUARD_RESOURCE_REASSIGNMENT =
            "sql/booking/guard_booking_resource_reassignment.sql";
    static final String RELEASE_ACTIVE_RESOURCE =
            "sql/booking/release_active_booking_resource.sql";
    static final String INSERT_INTERRUPTION =
            "sql/booking/insert_booking_interruption.sql";
    static final String ABORT_GROUP = "sql/booking/abort_booking_group.sql";
    static final String FIND_INTERRUPTION_BY_CODE =
            "sql/booking/find_booking_interruption_by_code.sql";
    static final String FIND_INTERRUPTION_PAGE =
            "sql/booking/find_booking_interruption_page.sql";
    static final String REVIEW_INTERRUPTION =
            "sql/booking/review_booking_interruption.sql";
    static final String LOCK_BY_IDS = "sql/booking/lock_bookings_by_ids.sql";
    static final String FIND_INTERRUPTION_BY_GROUP =
            "sql/booking/find_booking_interruptions_by_group.sql";
    static final String FIND_GROUP_INTERRUPTION_PAGE =
            "sql/booking/find_group_interruption_page.sql";

    private BookingSqlPaths() {
    }
}
