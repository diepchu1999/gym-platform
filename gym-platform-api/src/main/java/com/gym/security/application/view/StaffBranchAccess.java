package com.gym.security.application.view;

import java.util.List;

public record StaffBranchAccess(
        String code,
        String name,
        boolean active,
        List<String> effectivePermissions
) {
    public StaffBranchAccess {
        effectivePermissions = List.copyOf(effectivePermissions);
    }
}
