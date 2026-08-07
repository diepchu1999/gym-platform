package com.gym.kyc.adapter.out.persistence;

final class TrialUsageSqlPaths {
    static final String FIND_BY_MEMBER_ID = "sql/kyc/find_trial_usage_by_member_id.sql";
    static final String EXISTS_ACTIVE_AT = "sql/kyc/exists_active_trial_usage_at.sql";
    static final String INSERT = "sql/kyc/insert_trial_usage.sql";

    private TrialUsageSqlPaths() {
    }
}
