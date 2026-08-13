package com.gym.security.application.service;

import com.gym.branch.api.BranchDirectory;
import com.gym.branch.api.BranchRef;
import com.gym.identity.api.RolePermissionDirectory;
import com.gym.identity.api.RolePermissionRef;
import com.gym.security.api.BranchAuthorizationService;
import com.gym.security.application.view.StaffAccessScope;
import com.gym.staff.api.StaffAssignmentRef;
import com.gym.staff.api.StaffAuthorizationDirectory;
import com.gym.staff.api.StaffPrincipalRef;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StaffAccessProfileServiceTests {
    private static final String SUBJECT = "00000000-0000-0000-0000-000000000001";
    private static final StaffPrincipalRef STAFF = new StaffPrincipalRef(1, 2, "STF-001", "Le Tan");

    @Mock
    private BranchAuthorizationService authorizationService;
    @Mock
    private StaffAuthorizationDirectory staffDirectory;
    @Mock
    private RolePermissionDirectory permissionDirectory;
    @Mock
    private BranchDirectory branchDirectory;

    private StaffAccessProfileService service;

    @BeforeEach
    void setUp() {
        service = new StaffAccessProfileService(
                authorizationService,
                staffDirectory,
                permissionDirectory,
                branchDirectory
        );
        when(authorizationService.resolveStaffPrincipal(SUBJECT)).thenReturn(STAFF);
    }

    @Test
    void globalAssignmentAppliesToEveryActiveBranchAndMergesDirectPermissions() {
        when(staffDirectory.listActiveAssignments(STAFF.id())).thenReturn(List.of(
                new StaffAssignmentRef(11, STAFF.id(), null, 100),
                new StaffAssignmentRef(12, STAFF.id(), 20L, 200)
        ));
        when(permissionDirectory.findPermissionRefsByRoleIds(anyCollection())).thenReturn(List.of(
                new RolePermissionRef(100, "MEMBER_CREATE"),
                new RolePermissionRef(200, "CHECKIN_SUPPORT")
        ));
        when(branchDirectory.listActiveRefs()).thenReturn(List.of(
                new BranchRef(20, "BR-002", "Thu Duc", true),
                new BranchRef(10, "BR-001", "District 1", true)
        ));

        var result = service.handle(SUBJECT);

        assertEquals(StaffAccessScope.GLOBAL, result.accessScope());
        assertEquals(List.of("MEMBER_CREATE"), result.globalPermissions());
        assertEquals(List.of("BR-001", "BR-002"), result.branches().stream().map(branch -> branch.code()).toList());
        assertEquals(List.of("MEMBER_CREATE"), result.branches().get(0).effectivePermissions());
        assertEquals(List.of("CHECKIN_SUPPORT", "MEMBER_CREATE"), result.branches().get(1).effectivePermissions());
        verify(branchDirectory, never()).findRefsByIds(anyCollection());
    }

    @Test
    void branchScopedStaffOnlyReceivesAssignedBranches() {
        when(staffDirectory.listActiveAssignments(STAFF.id())).thenReturn(List.of(
                new StaffAssignmentRef(11, STAFF.id(), 20L, 200)
        ));
        when(permissionDirectory.findPermissionRefsByRoleIds(anyCollection())).thenReturn(List.of(
                new RolePermissionRef(200, "CHECKIN_SUPPORT")
        ));
        when(branchDirectory.findRefsByIds(anyCollection())).thenReturn(List.of(
                new BranchRef(20, "BR-002", "Thu Duc", true)
        ));

        var result = service.handle(SUBJECT);

        assertEquals(StaffAccessScope.BRANCH_SCOPED, result.accessScope());
        assertEquals(List.of(), result.globalPermissions());
        assertEquals(List.of("BR-002"), result.branches().stream().map(branch -> branch.code()).toList());
        assertEquals(List.of("CHECKIN_SUPPORT"), result.branches().getFirst().effectivePermissions());
        verify(branchDirectory, never()).listActiveRefs();
    }

    @Test
    void unassignedStaffReceivesExplicitEmptyAccessInsteadOfAnError() {
        when(staffDirectory.listActiveAssignments(STAFF.id())).thenReturn(List.of());

        var result = service.handle(SUBJECT);

        assertEquals(StaffAccessScope.UNASSIGNED, result.accessScope());
        assertEquals(List.of(), result.globalPermissions());
        assertEquals(List.of(), result.branches());
        verify(permissionDirectory, never()).findPermissionRefsByRoleIds(anyCollection());
    }
}
