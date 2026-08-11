package com.gym.promotion.adapter.out.persistence;

final class CouponSqlPaths {
    static final String FIND_BY_CODE = "sql/promotion/find_coupon_by_code.sql";
    static final String LOCK_BY_CODE = "sql/promotion/lock_coupon_by_code.sql";
    static final String FIND_BY_ID = "sql/promotion/find_coupon_by_id.sql";
    static final String SEARCH = "sql/promotion/search_coupons.sql";
    static final String FIND_RESERVATION = "sql/promotion/find_coupon_reservation.sql";
    static final String INSERT = "sql/promotion/insert_coupon.sql";
    static final String UPDATE = "sql/promotion/update_coupon.sql";
    static final String UPDATE_STATUS = "sql/promotion/update_coupon_status.sql";
    static final String RELEASE_EXPIRED_FOR_COUPON =
            "sql/promotion/release_expired_for_coupon.sql";
    static final String RELEASE_EXPIRED_BATCH =
            "sql/promotion/release_expired_coupon_batch.sql";
    static final String RESERVE = "sql/promotion/reserve_coupon.sql";
    static final String CONSUME = "sql/promotion/consume_coupon_reservation.sql";
    static final String RELEASE_FOR_ORDER = "sql/promotion/release_coupon_for_order.sql";

    private CouponSqlPaths() {
    }
}
