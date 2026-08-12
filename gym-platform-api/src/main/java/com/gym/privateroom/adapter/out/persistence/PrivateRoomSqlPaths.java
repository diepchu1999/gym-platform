package com.gym.privateroom.adapter.out.persistence;

final class PrivateRoomSqlPaths {
    static final String FIND_BY_CODE = "sql/privateroom/find_by_code.sql";
    static final String FIND_BY_ID = "sql/privateroom/find_by_id.sql";
    static final String SEARCH = "sql/privateroom/search.sql";
    static final String INSERT = "sql/privateroom/insert.sql";
    static final String UPDATE = "sql/privateroom/update.sql";
    static final String UPDATE_STATUS = "sql/privateroom/update_status.sql";
    static final String FIND_BOOKING_BY_BOOKING_ID =
            "sql/privateroom/find_booking_by_booking_id.sql";
    static final String FIND_BOOKING_REFS_BY_BOOKING_IDS =
            "sql/privateroom/find_booking_refs_by_booking_ids.sql";
    static final String FIND_QUOTA = "sql/privateroom/find_quota.sql";
    static final String FIND_RESERVATION_BY_BOOKING_ID =
            "sql/privateroom/find_reservation_by_booking_id.sql";
    static final String LOCK_ROOM = "sql/privateroom/lock_room.sql";
    static final String UPSERT_QUOTA = "sql/privateroom/upsert_quota.sql";
    static final String LOCK_QUOTA = "sql/privateroom/lock_quota.sql";
    static final String RELEASE_EXPIRED_FOR_QUOTA =
            "sql/privateroom/release_expired_reservations_for_quota.sql";
    static final String RELEASE_EXPIRED_BATCH =
            "sql/privateroom/release_next_expired_reservation_batch.sql";
    static final String CONSUME_QUOTA = "sql/privateroom/consume_quota.sql";
    static final String RESERVE_QUOTA = "sql/privateroom/reserve_quota.sql";
    static final String INSERT_RESERVATION = "sql/privateroom/insert_reservation.sql";
    static final String INSERT_BOOKING = "sql/privateroom/insert_booking.sql";
    static final String CLAIM_PAYMENT_ORDER =
            "sql/privateroom/claim_private_room_payment_order.sql";
    static final String RELEASE_HELD_RESERVATION =
            "sql/privateroom/release_held_reservation.sql";
    static final String CONSUME_HELD_RESERVATION =
            "sql/privateroom/consume_held_reservation.sql";
    static final String RESTORE_USED_QUOTA = "sql/privateroom/restore_used_quota.sql";

    private PrivateRoomSqlPaths() {
    }
}
