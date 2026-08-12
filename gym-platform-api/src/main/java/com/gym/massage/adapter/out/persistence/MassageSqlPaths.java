package com.gym.massage.adapter.out.persistence;

final class MassageSqlPaths {
    static final String FIND_SERVICE_BY_CODE = "sql/massage/find_service_by_code.sql";
    static final String FIND_SERVICE_BY_ID = "sql/massage/find_service_by_id.sql";
    static final String SEARCH_SERVICES = "sql/massage/search_services.sql";
    static final String INSERT_SERVICE = "sql/massage/insert_service.sql";
    static final String UPDATE_SERVICE = "sql/massage/update_service.sql";
    static final String FIND_ROOM_BY_CODE = "sql/massage/find_room_by_code.sql";
    static final String FIND_ROOM_BY_ID = "sql/massage/find_room_by_id.sql";
    static final String SEARCH_ROOMS = "sql/massage/search_rooms.sql";
    static final String INSERT_ROOM = "sql/massage/insert_room.sql";
    static final String UPDATE_ROOM = "sql/massage/update_room.sql";
    static final String UPDATE_ROOM_STATUS = "sql/massage/update_room_status.sql";
    static final String LIST_STAFF_AVAILABILITY =
            "sql/massage/list_staff_availability.sql";
    static final String LOCK_AVAILABILITY_SCHEDULE =
            "sql/massage/lock_availability_schedule.sql";
    static final String DELETE_STAFF_AVAILABILITY =
            "sql/massage/delete_staff_availability.sql";
    static final String INSERT_STAFF_AVAILABILITY =
            "sql/massage/insert_staff_availability.sql";
    static final String LOCK_ROOM = "sql/massage/lock_room.sql";
    static final String FIND_WEEKLY_USAGE = "sql/massage/find_weekly_usage.sql";
    static final String UPSERT_WEEKLY_USAGE = "sql/massage/upsert_weekly_usage.sql";
    static final String LOCK_WEEKLY_USAGE = "sql/massage/lock_weekly_usage.sql";
    static final String CONSUME_FREE_QUOTA = "sql/massage/consume_free_quota.sql";
    static final String INSERT_BOOKING = "sql/massage/insert_booking.sql";
    static final String FIND_BOOKING_BY_BOOKING_ID =
            "sql/massage/find_booking_by_booking_id.sql";
    static final String FIND_BOOKING_REFS_BY_BOOKING_IDS =
            "sql/massage/find_booking_refs_by_booking_ids.sql";
    static final String CLAIM_PAYMENT_ORDER =
            "sql/massage/claim_payment_order.sql";
    static final String RESTORE_FREE_QUOTA = "sql/massage/restore_free_quota.sql";
    static final String CONSUME_RECOVERY_CREDIT =
            "sql/massage/consume_recovery_credit.sql";
    static final String GRANT_RECOVERY_CREDIT =
            "sql/massage/grant_recovery_credit.sql";
    static final String FIND_RECOVERY_CREDIT_BY_SOURCE =
            "sql/massage/find_recovery_credit_by_source_booking.sql";
    static final String EXISTS_AVAILABLE_RECOVERY_CREDIT =
            "sql/massage/exists_available_recovery_credit.sql";

    private MassageSqlPaths() {
    }
}
