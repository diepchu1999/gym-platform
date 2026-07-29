package com.gym.kyc.adapter.out.persistence;

final class KycRequestSqlPaths {
    static final String GET_BY_CODE = "sql/kyc/get_kyc_request_by_code.sql";
    static final String LIST_BY_MEMBER_ID = "sql/kyc/list_kyc_requests_by_member_id.sql";
    static final String EXISTS_APPROVED_BY_MEMBER_ID = "sql/kyc/exists_approved_kyc_by_member_id.sql";
    static final String FIND_APPROVED_BY_MEMBER_ID = "sql/kyc/find_approved_kyc_by_member_id.sql";
    static final String INSERT = "sql/kyc/insert_kyc_request.sql";
    static final String UPDATE_REVIEW = "sql/kyc/update_kyc_request_review.sql";

    private KycRequestSqlPaths() {
    }
}
