package com.gym.finance.adapter.out.persistence;

final class InstallmentSqlPaths {
    static final String FIND_BY_CODE = "sql/finance/find_installment_by_code.sql";
    static final String FIND_LIVE_BY_ORDER_ID =
            "sql/finance/find_live_installment_by_order_id.sql";
    static final String INSERT_DRAFT = "sql/finance/insert_installment_draft.sql";
    static final String SUBMIT = "sql/finance/submit_installment.sql";
    static final String MARK_PENDING_PROVIDER_APPROVAL =
            "sql/finance/mark_installment_pending_provider_approval.sql";
    static final String APPROVE = "sql/finance/approve_installment.sql";
    static final String REJECT = "sql/finance/reject_installment.sql";
    static final String DISBURSE = "sql/finance/disburse_installment.sql";

    private InstallmentSqlPaths() {
    }
}
