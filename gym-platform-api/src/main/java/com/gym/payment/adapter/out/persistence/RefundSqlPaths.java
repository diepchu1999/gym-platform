package com.gym.payment.adapter.out.persistence;

final class RefundSqlPaths {
    static final String FIND_BY_CODE = "sql/payment/find_refund_by_code.sql";
    static final String FIND_BY_SOURCE = "sql/payment/find_refund_by_source.sql";
    static final String SEARCH = "sql/payment/search_refunds.sql";
    static final String LOCK_AVAILABLE_PAYMENTS =
            "sql/payment/lock_refundable_payments.sql";
    static final String INSERT_PENDING = "sql/payment/insert_pending_refund.sql";
    static final String INSERT_ALLOCATION = "sql/payment/insert_refund_allocation.sql";
    static final String COMPLETE = "sql/payment/complete_manual_refund.sql";

    private RefundSqlPaths() {
    }
}
