package com.gym.checkin.adapter.out.persistence;

final class CheckinSqlPaths {
    static final String CONSUME_ACTIVE_CHECKIN_TOKEN = "sql/checkin/consume_active_checkin_token.sql";
    static final String FIND_CHECKIN_TOKEN_BY_NONCE = "sql/checkin/find_checkin_token_by_nonce.sql";
    static final String INSERT_ALLOWED_CHECKIN_LOG = "sql/checkin/insert_allowed_checkin_log.sql";
    static final String INSERT_CHECKIN_TOKEN = "sql/checkin/insert_checkin_token.sql";
    static final String INSERT_DENIED_CHECKIN_LOG = "sql/checkin/insert_denied_checkin_log.sql";
    static final String LIST_CHECKINS_BY_BRANCH_ID = "sql/checkin/list_checkins_by_branch_id.sql";
    static final String LIST_CHECKINS_BY_MEMBER_ID = "sql/checkin/list_checkins_by_member_id.sql";

    private CheckinSqlPaths() {
    }
}
