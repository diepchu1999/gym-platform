package com.gym.identity.adapter.out.persistence;

final class RoleSqlPaths {
    static final String GET_ROLE_BY_CODE = "sql/identity/get_role_by_code.sql";
    static final String GET_ROLE_BY_ID = "sql/identity/get_role_by_id.sql";
    static final String EXISTS_ROLE_PERMISSION = "sql/identity/exists_role_permission.sql";
    static final String FIND_PERMISSION_REFS_BY_ROLE_IDS =
            "sql/identity/find_permission_refs_by_role_ids.sql";

    private RoleSqlPaths() {
    }
}
