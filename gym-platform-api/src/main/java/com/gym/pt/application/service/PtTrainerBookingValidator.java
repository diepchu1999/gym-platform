package com.gym.pt.application.service;

import com.gym.identity.api.RoleDirectory;
import com.gym.identity.api.RoleRef;
import com.gym.pt.application.port.out.ReadPtPort;
import com.gym.pt.domain.TrainerAvailabilityWindow;
import com.gym.pt.domain.TrainerProfileStatus;
import com.gym.shared.error.DomainException;
import com.gym.staff.api.StaffDirectory;
import com.gym.staff.api.StaffRef;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
class PtTrainerBookingValidator {
    private static final String PERSONAL_TRAINER = "PERSONAL_TRAINER";

    private final ReadPtPort readPort;
    private final StaffDirectory staffDirectory;
    private final RoleDirectory roleDirectory;

    PtTrainerBookingValidator(
            ReadPtPort readPort,
            StaffDirectory staffDirectory,
            RoleDirectory roleDirectory
    ) {
        this.readPort = readPort;
        this.staffDirectory = staffDirectory;
        this.roleDirectory = roleDirectory;
    }

    void requireBookable(ReadPtPort.TrainerProfileSource trainer, long branchId) {
        if (trainer.status() != TrainerProfileStatus.ACTIVE) {
            throw DomainException.validation("Trainer profile is inactive: " + trainer.code());
        }
        RoleRef role = roleDirectory.findRefByCode(PERSONAL_TRAINER)
                .orElseThrow(() -> DomainException.conflict(
                        "Required role is missing: " + PERSONAL_TRAINER
                ));
        StaffRef staff = staffDirectory.findRefById(trainer.staffId())
                .orElseThrow(() -> DomainException.validation(
                        "Trainer staff no longer exists: " + trainer.code()
                ));
        if (staffDirectory.findActiveAssignedByEmployeeCode(
                staff.employeeCode(),
                branchId,
                role.id()
        ).isEmpty()) {
            throw DomainException.validation(
                    "Trainer staff is not active with PERSONAL_TRAINER assignment at branch: "
                            + trainer.code()
            );
        }
    }

    List<TrainerAvailabilityWindow> availability(long trainerId) {
        return readPort.listAvailability(trainerId).stream()
                .map(source -> new TrainerAvailabilityWindow(
                        source.dayOfWeek(),
                        source.startTime(),
                        source.endTime()
                ))
                .toList();
    }
}
