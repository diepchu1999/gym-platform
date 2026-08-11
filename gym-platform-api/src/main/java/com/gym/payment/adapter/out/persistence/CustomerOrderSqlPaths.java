package com.gym.payment.adapter.out.persistence;

final class CustomerOrderSqlPaths {
    static final String FIND_BY_ID = "sql/payment/find_customer_order_by_id.sql";
    static final String FIND_BY_CODE = "sql/payment/find_customer_order_by_code.sql";
    static final String FIND_BY_IDEMPOTENCY_KEY =
            "sql/payment/find_customer_order_by_idempotency_key.sql";
    static final String LIST_ITEMS = "sql/payment/list_customer_order_items.sql";
    static final String SEARCH = "sql/payment/search_customer_orders.sql";
    static final String INSERT_DRAFT = "sql/payment/insert_customer_order_draft.sql";
    static final String INSERT_ITEM = "sql/payment/insert_customer_order_item.sql";
    static final String RECALCULATE_TOTAL =
            "sql/payment/recalculate_customer_order_total.sql";
    static final String APPLY_COUPON_PRICE = "sql/payment/apply_coupon_price.sql";
    static final String ATTACH_CONTRACT = "sql/payment/attach_contract_to_customer_order.sql";
    static final String MOVE_DRAFT_TO_PENDING_PAYMENT =
            "sql/payment/move_order_draft_to_pending_payment.sql";
    static final String MOVE_CLASS_PASS_DRAFT_TO_PENDING_PAYMENT =
            "sql/payment/move_class_pass_order_draft_to_pending_payment.sql";
    static final String MOVE_PT_SESSION_DRAFT_TO_PENDING_PAYMENT =
            "sql/payment/move_pt_session_order_draft_to_pending_payment.sql";
    static final String MOVE_PRIVATE_ROOM_DRAFT_TO_PENDING_PAYMENT =
            "sql/payment/move_private_room_order_draft_to_pending_payment.sql";
    static final String MOVE_MASSAGE_DRAFT_TO_PENDING_PAYMENT =
            "sql/payment/move_massage_order_draft_to_pending_payment.sql";
    static final String MOVE_INVENTORY_SALE_DRAFT_TO_PENDING_PAYMENT =
            "sql/payment/move_inventory_sale_order_draft_to_pending_payment.sql";
    static final String MARK_PENDING_PAID =
            "sql/payment/mark_order_pending_paid.sql";

    private CustomerOrderSqlPaths() {
    }
}
