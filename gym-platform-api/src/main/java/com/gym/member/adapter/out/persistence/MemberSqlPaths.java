package com.gym.member.adapter.out.persistence;

final class MemberSqlPaths {
    static final String GET_MEMBER_BY_CODE = "sql/member/get_member_by_code.sql";
    static final String GET_MEMBER_BY_ID = "sql/member/get_member_by_id.sql";
    static final String SEARCH_MEMBERS = "sql/member/search_members.sql";
    static final String EXISTS_MEMBER_BY_ID = "sql/member/exists_member_by_id.sql";
    static final String FIND_MEMBER_REF_BY_CODE = "sql/member/find_member_ref_by_code.sql";
    static final String FIND_MEMBER_REF_BY_USER_ACCOUNT_ID = "sql/member/find_member_ref_by_user_account_id.sql";
    static final String FIND_MEMBER_REF_BY_ID = "sql/member/find_member_ref_by_id.sql";
    static final String FIND_MEMBER_REFS_BY_IDS = "sql/member/find_member_refs_by_ids.sql";
    static final String INSERT_MEMBER = "sql/member/insert_member.sql";
    static final String UPDATE_MEMBER_PROFILE = "sql/member/update_member_profile.sql";
    static final String UPDATE_MEMBER_STATUS_BY_CODE = "sql/member/update_member_status_by_code.sql";
    static final String UPDATE_MEMBER_STATUS_BY_ID = "sql/member/update_member_status_by_id.sql";
    static final String RESTORE_MEMBER_STATUS_BY_CODE =
            "sql/member/restore_member_status_by_code.sql";
    static final String MARK_MEMBER_STUDENT_VERIFIED = "sql/member/mark_member_student_verified.sql";
    static final String LINK_MEMBER_USER_ACCOUNT = "sql/member/link_member_user_account.sql";

    private MemberSqlPaths() {
    }
}
