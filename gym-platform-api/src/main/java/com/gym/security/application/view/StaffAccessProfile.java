package com.gym.security.application.view;

import java.util.List;

public record StaffAccessProfile(
        String employeeCode,
        String fullName,
        StaffAccessScope accessScope,
        List<String> globalPermissions,
        List<StaffBranchAccess> branches
) {
    public StaffAccessProfile {
        globalPermissions = List.copyOf(globalPermissions);
        branches = List.copyOf(branches);
    }
}
