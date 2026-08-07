package com.gym.security.api;

import com.gym.staff.api.StaffPrincipalRef;

import java.util.Set;

public record BranchPermissionGrant(
        StaffPrincipalRef staff,
        Set<Long> grantingRoleIds
) {
    public BranchPermissionGrant {
        grantingRoleIds = Set.copyOf(grantingRoleIds);
    }

    public boolean isGrantedOnlyBy(long roleId) {
        return grantingRoleIds.size() == 1 && grantingRoleIds.contains(roleId);
    }
}
