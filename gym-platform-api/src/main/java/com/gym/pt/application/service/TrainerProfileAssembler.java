package com.gym.pt.application.service;

import com.gym.branch.api.BranchDirectory;
import com.gym.branch.api.BranchRef;
import com.gym.pt.application.port.out.ReadPtPort;
import com.gym.pt.application.view.TrainerProfileDetail;
import com.gym.shared.error.DomainException;
import com.gym.staff.api.StaffDirectory;
import com.gym.staff.api.StaffRef;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
class TrainerProfileAssembler {
    private final BranchDirectory branchDirectory;
    private final StaffDirectory staffDirectory;

    TrainerProfileAssembler(
            BranchDirectory branchDirectory,
            StaffDirectory staffDirectory
    ) {
        this.branchDirectory = branchDirectory;
        this.staffDirectory = staffDirectory;
    }

    TrainerProfileDetail toDetail(ReadPtPort.TrainerProfileSource source) {
        return toDetails(List.of(source)).getFirst();
    }

    List<TrainerProfileDetail> toDetails(
            List<ReadPtPort.TrainerProfileSource> sources
    ) {
        if (sources.isEmpty()) {
            return List.of();
        }
        Map<Long, StaffRef> staffById = staffDirectory.findRefsByIds(
                        distinctStaffIds(sources)
                )
                .stream()
                .collect(Collectors.toMap(StaffRef::id, Function.identity()));
        Map<Long, BranchRef> branchById = branchDirectory.findRefsByIds(
                        distinctBranchIds(sources)
                )
                .stream()
                .collect(Collectors.toMap(BranchRef::id, Function.identity()));

        return sources.stream()
                .map(source -> toDetail(
                        source,
                        requireStaff(staffById, source),
                        requireBranch(branchById, source)
                ))
                .toList();
    }

    private static TrainerProfileDetail toDetail(
            ReadPtPort.TrainerProfileSource source,
            StaffRef staff,
            BranchRef branch
    ) {
        return new TrainerProfileDetail(
                source.code(),
                staff.employeeCode(),
                staff.fullName(),
                branch.code(),
                branch.name(),
                source.trainerTierCode(),
                source.trainerTierName(),
                source.specialties(),
                source.pricePerSession(),
                source.currency(),
                source.status(),
                source.createdAt(),
                source.updatedAt()
        );
    }

    private static Collection<Long> distinctStaffIds(
            List<ReadPtPort.TrainerProfileSource> sources
    ) {
        return sources.stream().map(ReadPtPort.TrainerProfileSource::staffId).distinct().toList();
    }

    private static Collection<Long> distinctBranchIds(
            List<ReadPtPort.TrainerProfileSource> sources
    ) {
        return sources.stream().map(ReadPtPort.TrainerProfileSource::branchId).distinct().toList();
    }

    private static StaffRef requireStaff(
            Map<Long, StaffRef> staffById,
            ReadPtPort.TrainerProfileSource source
    ) {
        StaffRef staff = staffById.get(source.staffId());
        if (staff == null) {
            throw DomainException.conflict(
                    "Trainer staff no longer exists: " + source.code()
            );
        }
        return staff;
    }

    private static BranchRef requireBranch(
            Map<Long, BranchRef> branchById,
            ReadPtPort.TrainerProfileSource source
    ) {
        BranchRef branch = branchById.get(source.branchId());
        if (branch == null) {
            throw DomainException.conflict(
                    "Trainer branch no longer exists: " + source.code()
            );
        }
        return branch;
    }
}
