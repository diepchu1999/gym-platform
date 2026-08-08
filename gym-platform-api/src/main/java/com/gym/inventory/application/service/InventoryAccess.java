package com.gym.inventory.application.service;

import com.gym.branch.api.BranchDirectory;
import com.gym.branch.api.BranchRef;
import com.gym.security.api.BranchAuthorizationService;
import com.gym.security.api.SecurityPermission;
import com.gym.shared.error.DomainException;
import com.gym.staff.api.StaffPrincipalRef;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
class InventoryAccess {
    private final BranchDirectory branchDirectory;
    private final BranchAuthorizationService authorizationService;

    InventoryAccess(
            BranchDirectory branchDirectory,
            BranchAuthorizationService authorizationService
    ) {
        this.branchDirectory = branchDirectory;
        this.authorizationService = authorizationService;
    }

    BranchRef requireView(String keycloakUserId, String branchCode) {
        BranchRef branch = requireBranch(branchCode);
        authorizationService.requireBranchPermission(
                keycloakUserId,
                branch.code(),
                SecurityPermission.INVENTORY_VIEW
        );
        return branch;
    }

    ManagedBranch requireManage(String keycloakUserId, String branchCode) {
        BranchRef branch = requireActiveBranch(branchCode);
        StaffPrincipalRef actor = authorizationService.requireBranchPermission(
                keycloakUserId,
                branch.code(),
                SecurityPermission.INVENTORY_MANAGE
        );
        return new ManagedBranch(branch, actor);
    }

    BranchRef requireActiveBranch(String branchCode) {
        BranchRef branch = requireBranch(branchCode);
        if (!branch.active()) {
            throw DomainException.validation("Branch is inactive: " + branch.code());
        }
        return branch;
    }

    BranchRef requireBranchById(long branchId) {
        return branchDirectory.findRefById(branchId)
                .orElseThrow(() -> DomainException.conflict(
                        "Inventory branch no longer exists: " + branchId
                ));
    }

    Map<Long, BranchRef> requireBranchesByIds(Collection<Long> branchIds) {
        Map<Long, BranchRef> branches = branchDirectory.findRefsByIds(branchIds).stream()
                .collect(Collectors.toMap(BranchRef::id, Function.identity()));
        for (Long branchId : branchIds) {
            if (!branches.containsKey(branchId)) {
                throw DomainException.conflict(
                        "Inventory branch no longer exists: " + branchId
                );
            }
        }
        return branches;
    }

    private BranchRef requireBranch(String branchCode) {
        return branchDirectory.findRefByCode(branchCode)
                .orElseThrow(() -> DomainException.notFound(
                        "Branch not found: " + branchCode
                ));
    }

    record ManagedBranch(BranchRef branch, StaffPrincipalRef actor) {
    }
}
