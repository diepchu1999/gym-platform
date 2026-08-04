package com.gym.contract.adapter.out.persistence;

final class ContractSqlPaths {
    static final String FIND_BY_ID = "sql/contract/find_contract_by_id.sql";
    static final String FIND_BY_CODE = "sql/contract/find_contract_by_code.sql";
    static final String INSERT = "sql/contract/insert_contract.sql";
    static final String MOVE_DRAFT_TO_PENDING_SIGNATURE =
            "sql/contract/move_contract_draft_to_pending_signature.sql";
    static final String SIGN_PENDING = "sql/contract/sign_pending_contract.sql";
    static final String ACTIVATE_SIGNED_PENDING =
            "sql/contract/activate_signed_pending_contract.sql";

    private ContractSqlPaths() {
    }
}
