package com.gym.equipment.application.service;

import com.gym.branch.api.BranchDirectory;
import com.gym.branch.api.BranchRef;
import com.gym.branch.api.BranchRoomDirectory;
import com.gym.branch.api.BranchRoomRef;
import com.gym.security.api.BranchAuthorizationService;
import com.gym.security.api.SecurityPermission;
import com.gym.shared.error.DomainException;
import com.gym.staff.api.StaffPrincipalRef;
import org.springframework.stereotype.Component;

@Component
class EquipmentAccess {
    private final BranchDirectory branchDirectory;
    private final BranchRoomDirectory roomDirectory;
    private final BranchAuthorizationService authorizationService;

    EquipmentAccess(
            BranchDirectory branchDirectory,
            BranchRoomDirectory roomDirectory,
            BranchAuthorizationService authorizationService
    ) {
        this.branchDirectory = branchDirectory;
        this.roomDirectory = roomDirectory;
        this.authorizationService = authorizationService;
    }

    BranchRef requireView(String keycloakUserId, String branchCode) {
        BranchRef branch = requireBranch(branchCode);
        authorizationService.requireBranchPermission(
                keycloakUserId,
                branch.code(),
                SecurityPermission.MAINTENANCE_VIEW
        );
        return branch;
    }

    ManagedBranch requireReport(String keycloakUserId, String branchCode) {
        return requirePermission(
                keycloakUserId,
                branchCode,
                SecurityPermission.MAINTENANCE_REPORT
        );
    }

    ManagedBranch requireManage(String keycloakUserId, String branchCode) {
        return requirePermission(
                keycloakUserId,
                branchCode,
                SecurityPermission.MAINTENANCE_MANAGE
        );
    }

    BranchRef requireBranchById(long branchId) {
        return branchDirectory.findRefById(branchId)
                .orElseThrow(() -> DomainException.conflict(
                        "Equipment branch no longer exists: " + branchId
                ));
    }

    BranchRoomRef requireRoom(BranchRef branch, String roomCode) {
        if (roomCode == null) {
            return null;
        }
        BranchRoomRef room = roomDirectory.findRefByBranchAndCode(
                branch.code(),
                roomCode
        ).orElseThrow(() -> DomainException.validation(
                "roomCode not found at branch " + branch.code() + ": " + roomCode
        ));
        if (room.branchId() != branch.id()) {
            throw DomainException.validation(
                    "Room " + room.code() + " does not belong to branch " + branch.code()
            );
        }
        return room;
    }

    private ManagedBranch requirePermission(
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
                .orElseThrow(() -> DomainException.notFound(
                        "Branch not found: " + branchCode
                ));
    }

    record ManagedBranch(BranchRef branch, StaffPrincipalRef actor) {
    }
}
