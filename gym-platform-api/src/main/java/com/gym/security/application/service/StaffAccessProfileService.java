package com.gym.security.application.service;

import com.gym.branch.api.BranchDirectory;
import com.gym.branch.api.BranchRef;
import com.gym.identity.api.RolePermissionDirectory;
import com.gym.identity.api.RolePermissionRef;
import com.gym.security.api.BranchAuthorizationService;
import com.gym.security.application.port.in.GetCurrentStaffAccessUseCase;
import com.gym.security.application.view.StaffAccessProfile;
import com.gym.security.application.view.StaffAccessScope;
import com.gym.security.application.view.StaffBranchAccess;
import com.gym.staff.api.StaffAssignmentRef;
import com.gym.staff.api.StaffAuthorizationDirectory;
import com.gym.staff.api.StaffPrincipalRef;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
class StaffAccessProfileService implements GetCurrentStaffAccessUseCase {
    private final BranchAuthorizationService authorizationService;
    private final StaffAuthorizationDirectory staffDirectory;
    private final RolePermissionDirectory permissionDirectory;
    private final BranchDirectory branchDirectory;

    StaffAccessProfileService(
            BranchAuthorizationService authorizationService,
            StaffAuthorizationDirectory staffDirectory,
            RolePermissionDirectory permissionDirectory,
            BranchDirectory branchDirectory
    ) {
        this.authorizationService = authorizationService;
        this.staffDirectory = staffDirectory;
        this.permissionDirectory = permissionDirectory;
        this.branchDirectory = branchDirectory;
    }

    @Override
    @Transactional(readOnly = true)
    public StaffAccessProfile handle(String keycloakUserId) {
        StaffPrincipalRef staff = authorizationService.resolveStaffPrincipal(keycloakUserId);
        List<StaffAssignmentRef> assignments = staffDirectory.listActiveAssignments(staff.id());
        if (assignments.isEmpty()) {
            return new StaffAccessProfile(
                    staff.employeeCode(),
                    staff.fullName(),
                    StaffAccessScope.UNASSIGNED,
                    List.of(),
                    List.of()
            );
        }

        Set<Long> roleIds = assignments.stream()
                .map(StaffAssignmentRef::roleId)
                .collect(java.util.stream.Collectors.toUnmodifiableSet());
        Map<Long, Set<String>> permissionsByRole = indexPermissions(
                permissionDirectory.findPermissionRefsByRoleIds(roleIds)
        );

        Set<Long> globalRoleIds = roleIdsForBranch(assignments, null);
        boolean global = !globalRoleIds.isEmpty();
        List<BranchRef> branches = global
                ? branchDirectory.listActiveRefs()
                : branchDirectory.findRefsByIds(branchIds(assignments));
        List<String> globalPermissions = permissionsForRoles(globalRoleIds, permissionsByRole);

        List<StaffBranchAccess> branchAccess = branches.stream()
                .sorted(java.util.Comparator.comparing(BranchRef::name).thenComparing(BranchRef::code))
                .map(branch -> new StaffBranchAccess(
                        branch.code(),
                        branch.name(),
                        branch.active(),
                        effectivePermissions(
                                assignments,
                                branch.id(),
                                globalRoleIds,
                                permissionsByRole
                        )
                ))
                .toList();

        return new StaffAccessProfile(
                staff.employeeCode(),
                staff.fullName(),
                global ? StaffAccessScope.GLOBAL : StaffAccessScope.BRANCH_SCOPED,
                globalPermissions,
                branchAccess
        );
    }

    private static Map<Long, Set<String>> indexPermissions(List<RolePermissionRef> refs) {
        Map<Long, Set<String>> indexed = new HashMap<>();
        for (RolePermissionRef ref : refs) {
            indexed.computeIfAbsent(ref.roleId(), ignored -> new HashSet<>())
                    .add(ref.permissionCode());
        }
        return indexed;
    }

    private static Set<Long> branchIds(List<StaffAssignmentRef> assignments) {
        return assignments.stream()
                .map(StaffAssignmentRef::branchId)
                .filter(java.util.Objects::nonNull)
                .collect(java.util.stream.Collectors.toUnmodifiableSet());
    }

    private static Set<Long> roleIdsForBranch(List<StaffAssignmentRef> assignments, Long branchId) {
        return assignments.stream()
                .filter(assignment -> java.util.Objects.equals(assignment.branchId(), branchId))
                .map(StaffAssignmentRef::roleId)
                .collect(java.util.stream.Collectors.toUnmodifiableSet());
    }

    private static List<String> effectivePermissions(
            List<StaffAssignmentRef> assignments,
            long branchId,
            Set<Long> globalRoleIds,
            Map<Long, Set<String>> permissionsByRole
    ) {
        Set<Long> effectiveRoleIds = new HashSet<>(globalRoleIds);
        effectiveRoleIds.addAll(roleIdsForBranch(assignments, branchId));
        return permissionsForRoles(effectiveRoleIds, permissionsByRole);
    }

    private static List<String> permissionsForRoles(
            Collection<Long> roleIds,
            Map<Long, Set<String>> permissionsByRole
    ) {
        return roleIds.stream()
                .flatMap(roleId -> permissionsByRole.getOrDefault(roleId, Set.of()).stream())
                .distinct()
                .sorted()
                .toList();
    }
}
