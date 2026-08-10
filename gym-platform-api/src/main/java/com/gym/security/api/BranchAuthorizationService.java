package com.gym.security.api;

import com.gym.staff.api.StaffPrincipalRef;

public interface BranchAuthorizationService {
    StaffPrincipalRef requireBranchPermission(
            String keycloakUserId,
            String branchCode,
            SecurityPermission permission
    );

    BranchPermissionGrant requireBranchPermissionGrant(
            String keycloakUserId,
            String branchCode,
            SecurityPermission permission
    );

    StaffPrincipalRef requireGlobalPermission(String keycloakUserId, SecurityPermission permission);

    StaffPrincipalRef resolveStaffPrincipal(String keycloakUserId);
}
