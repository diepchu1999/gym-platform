package com.gym.pt.adapter.out.persistence;

final class PtSqlPaths {
    static final String FIND_TRAINER_BY_CODE = "sql/pt/find_trainer_by_code.sql";
    static final String FIND_TRAINER_BY_STAFF_ID = "sql/pt/find_trainer_by_staff_id.sql";
    static final String FIND_TRAINERS_BY_IDS = "sql/pt/find_trainers_by_ids.sql";
    static final String SEARCH_TRAINERS = "sql/pt/search_trainers.sql";
    static final String FIND_TRAINER_TIER_BY_CODE =
            "sql/pt/find_trainer_tier_by_code.sql";
    static final String SEARCH_TRAINER_TIERS = "sql/pt/search_trainer_tiers.sql";
    static final String FIND_PACKAGE_PLAN_TIER = "sql/pt/find_package_plan_tier.sql";
    static final String FIND_SESSION_PASS_BY_CODE =
            "sql/pt/find_session_pass_by_code.sql";
    static final String FIND_SESSION_PASS_BY_SOURCE_ORDER_ID =
            "sql/pt/find_session_pass_by_source_order_id.sql";
    static final String FIND_PT_BOOKING_BY_BOOKING_ID =
            "sql/pt/find_pt_booking_by_booking_id.sql";
    static final String FIND_BOOKING_REFS_BY_BOOKING_IDS =
            "sql/pt/find_booking_refs_by_booking_ids.sql";
    static final String FIND_ACTIVE_MEMBER_PASSES =
            "sql/pt/find_active_member_passes.sql";
    static final String HAS_COMPLETED_SESSION = "sql/pt/has_completed_session.sql";
    static final String LIST_TRAINER_AVAILABILITY =
            "sql/pt/list_trainer_availability.sql";
    static final String INSERT_TRAINER_PROFILE = "sql/pt/insert_trainer_profile.sql";
    static final String INSERT_TRAINER_TIER = "sql/pt/insert_trainer_tier.sql";
    static final String UPDATE_TRAINER_TIER = "sql/pt/update_trainer_tier.sql";
    static final String UPSERT_PACKAGE_PLAN_TIER =
            "sql/pt/upsert_package_plan_tier.sql";
    static final String CONSUME_SESSION_PASS = "sql/pt/consume_session_pass.sql";
    static final String INSERT_PT_BOOKING = "sql/pt/insert_pt_booking.sql";
    static final String INSERT_PAID_SESSION_PASS =
            "sql/pt/insert_paid_session_pass.sql";
    static final String CLAIM_ENTITLEMENT_RESTORATION =
            "sql/pt/claim_entitlement_restoration.sql";
    static final String RESTORE_SESSION_PASS = "sql/pt/restore_session_pass.sql";
    static final String MARK_COMPLETED_BY_TRAINER =
            "sql/pt/mark_completed_by_trainer.sql";
    static final String REASSIGN_PT_BOOKING_TRAINER =
            "sql/pt/reassign_pt_booking_trainer.sql";
    static final String UPDATE_TRAINER_PROFILE = "sql/pt/update_trainer_profile.sql";
    static final String LOCK_TRAINER_PROFILE = "sql/pt/lock_trainer_profile.sql";
    static final String DELETE_TRAINER_AVAILABILITY =
            "sql/pt/delete_trainer_availability.sql";
    static final String INSERT_TRAINER_AVAILABILITY =
            "sql/pt/insert_trainer_availability.sql";

    private PtSqlPaths() {
    }
}
