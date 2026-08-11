package com.gym.crm.application.service;

import com.gym.branch.api.BranchDirectory;
import com.gym.branch.api.BranchRef;
import com.gym.security.api.BranchAuthorizationService;
import com.gym.security.api.SecurityPermission;
import com.gym.shared.error.DomainException;
import com.gym.staff.api.StaffDirectory;
import com.gym.staff.api.StaffPrincipalRef;
import com.gym.staff.api.StaffRef;
import org.springframework.stereotype.Component;

@Component
class CrmAccess {
    private final BranchDirectory branchDirectory;
    private final StaffDirectory staffDirectory;
    private final BranchAuthorizationService authorizationService;

    CrmAccess(
            BranchDirectory branchDirectory,
            StaffDirectory staffDirectory,
            BranchAuthorizationService authorizationService
    ) {
        this.branchDirectory = branchDirectory;
        this.staffDirectory = staffDirectory;
        this.authorizationService = authorizationService;
    }

    BranchRef requireView(String keycloakUserId, String branchCode) {
        BranchRef branch = requireBranch(branchCode);
        authorizationService.requireBranchPermission(
                keycloakUserId,
                branch.code(),
                SecurityPermission.CRM_VIEW
        );
        return branch;
    }

    ManagedBranch requireLeadManage(String keycloakUserId, String branchCode) {
        return requireManage(keycloakUserId, branchCode, SecurityPermission.CRM_LEAD_MANAGE);
    }

    ManagedBranch requireCareManage(String keycloakUserId, String branchCode) {
        return requireManage(keycloakUserId, branchCode, SecurityPermission.CRM_CARE_MANAGE);
    }

    ManagedBranch requireTicketCreate(String keycloakUserId, String branchCode) {
        return requireManage(keycloakUserId, branchCode, SecurityPermission.CRM_TICKET_CREATE);
    }

    ManagedBranch requireTicketManage(String keycloakUserId, String branchCode) {
        return requireManage(keycloakUserId, branchCode, SecurityPermission.CRM_TICKET_MANAGE);
    }

    BranchRef requireBranchById(long branchId) {
        return branchDirectory.findRefById(branchId)
                .orElseThrow(() -> DomainException.conflict(
                        "CRM branch no longer exists: " + branchId
                ));
    }

    StaffRef requireAssignee(String employeeCode, BranchRef branch) {
        return staffDirectory.findActiveAssignedByEmployeeCode(employeeCode, branch.id())
                .orElseThrow(() -> DomainException.validation(
                        "assigneeEmployeeCode must identify an active staff member assigned to branch "
                                + branch.code()
                ));
    }

    StaffRef optionalAssignee(String employeeCode, BranchRef branch) {
        return employeeCode == null ? null : requireAssignee(employeeCode, branch);
    }

    private ManagedBranch requireManage(
            String keycloakUserId,
            String branchCode,
            SecurityPermission permission
    ) {
        BranchRef branch = requireBranch(branchCode);
        if (!branch.active()) {
            throw DomainException.validation("Branch is inactive: " + branch.code());
        }
        StaffPrincipalRef actor = authorizationService.requireBranchPermission(
                keycloakUserId,
                branch.code(),
                permission
        );
        return new ManagedBranch(branch, actor);
    }

    private BranchRef requireBranch(String branchCode) {
        return branchDirectory.findRefByCode(branchCode)
                .orElseThrow(() -> DomainException.notFound("Branch not found: " + branchCode));
    }

    record ManagedBranch(BranchRef branch, StaffPrincipalRef actor) {
    }
}
