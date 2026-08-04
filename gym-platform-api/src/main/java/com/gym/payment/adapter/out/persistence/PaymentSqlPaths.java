package com.gym.payment.adapter.out.persistence;

final class PaymentSqlPaths {
    static final String FIND_BY_ID = "sql/payment/find_payment_by_id.sql";
    static final String FIND_BY_CODE = "sql/payment/find_payment_by_code.sql";
    static final String FIND_BY_IDEMPOTENCY_KEY =
            "sql/payment/find_payment_by_idempotency_key.sql";
    static final String FIND_LIVE_BY_ORDER_ID =
            "sql/payment/find_live_payment_by_order_id.sql";
    static final String FIND_BY_PROVIDER_TRANSACTION =
            "sql/payment/find_payment_by_provider_transaction.sql";
    static final String SEARCH = "sql/payment/search_payments.sql";
    static final String INSERT_PENDING = "sql/payment/insert_pending_payment.sql";
    static final String MARK_PENDING_PAID = "sql/payment/mark_payment_pending_paid.sql";
    static final String MARK_ONLINE_PENDING_PAID =
            "sql/payment/mark_online_payment_pending_paid.sql";
    static final String MARK_ONLINE_PENDING_FAILED =
            "sql/payment/mark_online_payment_pending_failed.sql";
    static final String MARK_ONLINE_PENDING_EXPIRED =
            "sql/payment/mark_online_payment_pending_expired.sql";

    private PaymentSqlPaths() {
    }
}
