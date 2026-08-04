package com.gym.kyc.adapter.out.persistence;

final class StudentVerificationSqlPaths {
    static final String GET_BY_CODE = "sql/kyc/get_student_verification_by_code.sql";
    static final String LIST_BY_MEMBER_ID = "sql/kyc/list_student_verifications_by_member_id.sql";
    static final String EXISTS_APPROVED_AT = "sql/kyc/exists_approved_student_verification_at.sql";
    static final String INSERT = "sql/kyc/insert_student_verification.sql";
    static final String UPDATE_REVIEW = "sql/kyc/update_student_verification_review.sql";

    private StudentVerificationSqlPaths() {
    }
}
