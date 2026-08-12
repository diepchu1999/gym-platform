package com.gym.membership.adapter.out.persistence;

final class MembershipSqlPaths {
    static final String FIND_ACTIVE_MEMBERSHIP_BY_MEMBER_ID = "sql/membership/find_active_membership_by_member_id.sql";
    static final String FIND_ACTIVE_MEMBER_VIEW = "sql/membership/find_active_member_view.sql";
    static final String GET_MEMBERSHIP_BY_CODE = "sql/membership/get_membership_by_code.sql";
    static final String FIND_MEMBERSHIP_BY_CONTRACT_ID =
            "sql/membership/find_membership_by_contract_id.sql";
    static final String HAS_ACTIVE_MEMBERSHIP = "sql/membership/has_active_membership.sql";
    static final String INSERT_MEMBERSHIP = "sql/membership/insert_membership.sql";
    static final String INSERT_PAID_MEMBERSHIP = "sql/membership/insert_paid_membership.sql";
    static final String LIST_MEMBERSHIPS_BY_MEMBER_ID = "sql/membership/list_memberships_by_member_id.sql";
    static final String UPDATE_MEMBERSHIP_STATUS = "sql/membership/update_membership_status.sql";
    static final String FIND_PRIVATE_ROOM_ENTITLEMENT =
            "sql/membership/find_private_room_entitlement.sql";
    static final String FIND_MASSAGE_ENTITLEMENT =
            "sql/membership/find_massage_entitlement.sql";

    private MembershipSqlPaths() {
    }
}
