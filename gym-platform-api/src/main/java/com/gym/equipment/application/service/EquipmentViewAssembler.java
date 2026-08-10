package com.gym.equipment.application.service;

import com.gym.branch.api.BranchDirectory;
import com.gym.branch.api.BranchRef;
import com.gym.branch.api.BranchRoomDirectory;
import com.gym.branch.api.BranchRoomRef;
import com.gym.equipment.application.port.out.ReadEquipmentPort;
import com.gym.equipment.application.view.EquipmentAssetDetail;
import com.gym.equipment.application.view.MaintenanceHistoryListItem;
import com.gym.equipment.application.view.MaintenanceTicketDetail;
import com.gym.equipment.domain.MaintenanceReporterType;
import com.gym.member.api.MemberDirectory;
import com.gym.member.api.MemberRef;
import com.gym.shared.error.DomainException;
import com.gym.staff.api.StaffDirectory;
import com.gym.staff.api.StaffRef;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
class EquipmentViewAssembler {
    private final BranchDirectory branchDirectory;
    private final BranchRoomDirectory roomDirectory;
    private final StaffDirectory staffDirectory;
    private final MemberDirectory memberDirectory;

    EquipmentViewAssembler(
            BranchDirectory branchDirectory,
            BranchRoomDirectory roomDirectory,
            StaffDirectory staffDirectory,
            MemberDirectory memberDirectory
    ) {
        this.branchDirectory = branchDirectory;
        this.roomDirectory = roomDirectory;
        this.staffDirectory = staffDirectory;
        this.memberDirectory = memberDirectory;
    }

    List<EquipmentAssetDetail> assets(
            Collection<ReadEquipmentPort.EquipmentAssetSource> sources
    ) {
        Map<Long, BranchRef> branches = branches(sources.stream()
                .map(ReadEquipmentPort.EquipmentAssetSource::branchId)
                .collect(Collectors.toSet()));
        Map<Long, BranchRoomRef> rooms = rooms(sources.stream()
                .map(ReadEquipmentPort.EquipmentAssetSource::roomId)
                .filter(java.util.Objects::nonNull)
                .collect(Collectors.toSet()));
        return sources.stream().map(source -> {
            BranchRef branch = require(branches, source.branchId(), "branch");
            BranchRoomRef room = source.roomId() == null
                    ? null
                    : require(rooms, source.roomId(), "room");
            return new EquipmentAssetDetail(
                    source.assetCode(),
                    source.name(),
                    source.category(),
                    branch.code(),
                    branch.name(),
                    room == null ? null : room.code(),
                    room == null ? null : room.name(),
                    source.area(),
                    source.status(),
                    source.purchaseDate(),
                    source.supplier(),
                    source.nextMaintenanceDate(),
                    source.qrCode(),
                    source.createdAt(),
                    source.updatedAt()
            );
        }).toList();
    }

    List<MaintenanceTicketDetail> tickets(
            Collection<ReadEquipmentPort.MaintenanceTicketSource> sources
    ) {
        Map<Long, BranchRef> branches = branches(sources.stream()
                .map(ReadEquipmentPort.MaintenanceTicketSource::branchId)
                .collect(Collectors.toSet()));
        Set<Long> staffIds = new HashSet<>();
        Set<Long> memberIds = new HashSet<>();
        for (ReadEquipmentPort.MaintenanceTicketSource source : sources) {
            staffIds.add(source.enteredByStaffId());
            if (source.assignedTo() != null) {
                staffIds.add(source.assignedTo());
            }
            if (source.reporterType() == MaintenanceReporterType.STAFF) {
                staffIds.add(source.reportedBy());
            } else {
                memberIds.add(source.reportedBy());
            }
        }
        Map<Long, StaffRef> staff = staffDirectory.findRefsByIds(staffIds).stream()
                .collect(Collectors.toMap(StaffRef::id, Function.identity()));
        Map<Long, MemberRef> members = memberDirectory.findRefsByIds(memberIds).stream()
                .collect(Collectors.toMap(MemberRef::id, Function.identity()));
        return sources.stream().map(source -> {
            BranchRef branch = require(branches, source.branchId(), "branch");
            StaffRef enteredBy = require(staff, source.enteredByStaffId(), "staff");
            StaffRef assignee = source.assignedTo() == null
                    ? null
                    : require(staff, source.assignedTo(), "staff");
            String reporterCode;
            String reporterName;
            if (source.reporterType() == MaintenanceReporterType.STAFF) {
                StaffRef reporter = require(staff, source.reportedBy(), "staff reporter");
                reporterCode = reporter.employeeCode();
                reporterName = reporter.fullName();
            } else {
                MemberRef reporter = require(members, source.reportedBy(), "member reporter");
                reporterCode = reporter.code();
                reporterName = reporter.fullName();
            }
            return new MaintenanceTicketDetail(
                    source.ticketCode(),
                    source.assetCode(),
                    source.assetName(),
                    branch.code(),
                    branch.name(),
                    source.reporterType(),
                    reporterCode,
                    reporterName,
                    enteredBy.employeeCode(),
                    enteredBy.fullName(),
                    assignee == null ? null : assignee.employeeCode(),
                    assignee == null ? null : assignee.fullName(),
                    source.issueDescription(),
                    source.imageKey(),
                    source.status(),
                    source.priority(),
                    source.cost(),
                    source.resolution(),
                    source.resolvedAt(),
                    source.createdAt(),
                    source.updatedAt()
            );
        }).toList();
    }

    List<MaintenanceHistoryListItem> history(
            Collection<ReadEquipmentPort.MaintenanceHistorySource> sources
    ) {
        Map<Long, StaffRef> staff = staffDirectory.findRefsByIds(sources.stream()
                        .map(ReadEquipmentPort.MaintenanceHistorySource::performedBy)
                        .collect(Collectors.toSet()))
                .stream()
                .collect(Collectors.toMap(StaffRef::id, Function.identity()));
        return sources.stream().map(source -> {
            StaffRef actor = require(staff, source.performedBy(), "staff actor");
            return new MaintenanceHistoryListItem(
                    source.assetCode(),
                    source.ticketCode(),
                    source.action(),
                    source.note(),
                    source.cost(),
                    actor.employeeCode(),
                    actor.fullName(),
                    source.performedAt()
            );
        }).toList();
    }

    private Map<Long, BranchRef> branches(Set<Long> ids) {
        return branchDirectory.findRefsByIds(ids).stream()
                .collect(Collectors.toMap(BranchRef::id, Function.identity()));
    }

    private Map<Long, BranchRoomRef> rooms(Set<Long> ids) {
        return roomDirectory.findRoomRefsByIds(ids).stream()
                .collect(Collectors.toMap(BranchRoomRef::id, Function.identity()));
    }

    private static <T> T require(Map<Long, T> values, long id, String label) {
        T value = values.get(id);
        if (value == null) {
            throw DomainException.conflict(
                    "Equipment " + label + " reference no longer exists: " + id
            );
        }
        return value;
    }
}
