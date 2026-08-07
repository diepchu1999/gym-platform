package com.gym.pt.application.service;

import com.gym.branch.api.BranchDirectory;
import com.gym.branch.api.BranchRef;
import com.gym.identity.api.RoleDirectory;
import com.gym.identity.api.RoleRef;
import com.gym.messaging.api.OutboxRecorder;
import com.gym.pt.application.command.CreateTrainerProfileCommand;
import com.gym.pt.application.command.UpdateTrainerProfileCommand;
import com.gym.pt.application.port.in.ManageTrainerProfileUseCase;
import com.gym.pt.application.port.out.ReadPtPort;
import com.gym.pt.application.port.out.WritePtPort;
import com.gym.pt.application.view.TrainerProfileDetail;
import com.gym.pt.domain.TrainerProfileStatus;
import com.gym.pt.domain.TrainerTierStatus;
import com.gym.security.api.BranchAuthorizationService;
import com.gym.security.api.SecurityPermission;
import com.gym.shared.error.DomainException;
import com.gym.shared.persistence.SqlErrors;
import com.gym.staff.api.StaffDirectory;
import com.gym.staff.api.StaffRef;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.Map;

@Service
class TrainerProfileCommandService implements ManageTrainerProfileUseCase {
    private static final String PERSONAL_TRAINER = "PERSONAL_TRAINER";
    private static final String STAFF_UNIQUE_CONSTRAINT = "trainer_profile_staff_id_key";

    private final ReadPtPort readPort;
    private final WritePtPort writePort;
    private final BranchDirectory branchDirectory;
    private final StaffDirectory staffDirectory;
    private final RoleDirectory roleDirectory;
    private final BranchAuthorizationService authorizationService;
    private final TrainerProfileAssembler assembler;
    private final OutboxRecorder outboxRecorder;
    private final Clock clock;

    TrainerProfileCommandService(
            ReadPtPort readPort,
            WritePtPort writePort,
            BranchDirectory branchDirectory,
            StaffDirectory staffDirectory,
            RoleDirectory roleDirectory,
            BranchAuthorizationService authorizationService,
            TrainerProfileAssembler assembler,
            OutboxRecorder outboxRecorder,
            Clock clock
    ) {
        this.readPort = readPort;
        this.writePort = writePort;
        this.branchDirectory = branchDirectory;
        this.staffDirectory = staffDirectory;
        this.roleDirectory = roleDirectory;
        this.authorizationService = authorizationService;
        this.assembler = assembler;
        this.outboxRecorder = outboxRecorder;
        this.clock = clock;
    }

    @Override
    @Transactional
    public TrainerProfileDetail create(CreateTrainerProfileCommand command) {
        BranchRef branch = requireActiveBranch(command.branchCode());
        authorizationService.requireBranchPermission(
                command.keycloakUserId(),
                branch.code(),
                SecurityPermission.PT_PROFILE_MANAGE
        );
        StaffRef staff = requireActiveTrainerAssignment(
                command.employeeCode(),
                branch.id()
        );
        ReadPtPort.TrainerTierSource tier = requireActiveTier(command.trainerTierCode());
        if (readPort.findTrainerByStaffId(staff.id()).isPresent()) {
            throw DomainException.conflict(
                    "Staff already has a trainer profile: " + staff.employeeCode()
            );
        }

        WritePtPort.InsertedTrainerProfile inserted;
        try {
            inserted = writePort.insertTrainer(new WritePtPort.NewTrainerProfile(
                    staff.id(),
                    branch.id(),
                    tier.id(),
                    command.specialties(),
                    command.pricePerSession(),
                    command.currency()
            ));
        } catch (DataIntegrityViolationException exception) {
            if (SqlErrors.mentionsConstraint(exception, STAFF_UNIQUE_CONSTRAINT)) {
                throw DomainException.conflict(
                        "Staff already has a trainer profile: " + staff.employeeCode()
                );
            }
            throw exception;
        }
        recordEvent(inserted.id(), inserted.code(), "TrainerProfileCreated");
        return reload(inserted.code());
    }

    @Override
    @Transactional
    public TrainerProfileDetail update(UpdateTrainerProfileCommand command) {
        ReadPtPort.TrainerProfileSource trainer = requireTrainer(command.trainerCode());
        BranchRef branch = requireBranch(trainer);
        authorizationService.requireBranchPermission(
                command.keycloakUserId(),
                branch.code(),
                SecurityPermission.PT_PROFILE_MANAGE
        );
        if (command.status() == TrainerProfileStatus.ACTIVE) {
            StaffRef staff = staffDirectory.findRefById(trainer.staffId())
                    .orElseThrow(() -> DomainException.conflict(
                            "Trainer staff no longer exists: " + trainer.code()
                    ));
            requireActiveTrainerAssignment(staff.employeeCode(), branch.id());
        }
        ReadPtPort.TrainerTierSource tier = requireActiveTier(command.trainerTierCode());

        int updated = writePort.updateTrainer(new WritePtPort.TrainerProfileUpdate(
                trainer.id(),
                tier.id(),
                command.specialties(),
                command.pricePerSession(),
                command.currency(),
                command.status()
        ));
        if (updated == 0) {
            throw DomainException.conflict(
                    "Trainer profile was concurrently removed: " + trainer.code()
            );
        }
        recordEvent(trainer.id(), trainer.code(), "TrainerProfileUpdated");
        return reload(trainer.code());
    }

    private BranchRef requireActiveBranch(String branchCode) {
        BranchRef branch = branchDirectory.findRefByCode(branchCode)
                .orElseThrow(() -> DomainException.validation(
                        "branchCode not found: " + branchCode
                ));
        if (!branch.active()) {
            throw DomainException.validation("Branch is inactive: " + branch.code());
        }
        return branch;
    }

    private StaffRef requireActiveTrainerAssignment(String employeeCode, long branchId) {
        RoleRef trainerRole = roleDirectory.findRefByCode(PERSONAL_TRAINER)
                .orElseThrow(() -> DomainException.conflict(
                        "Required role is missing: " + PERSONAL_TRAINER
                ));
        return staffDirectory.findActiveAssignedByEmployeeCode(
                        employeeCode,
                        branchId,
                        trainerRole.id()
                )
                .orElseThrow(() -> DomainException.validation(
                        "Staff is not active with PERSONAL_TRAINER assignment at branch: "
                                + employeeCode
                ));
    }

    private ReadPtPort.TrainerProfileSource requireTrainer(String code) {
        return readPort.findTrainerByCode(code)
                .orElseThrow(() -> DomainException.notFound(
                        "Trainer profile not found: " + code
                ));
    }

    private ReadPtPort.TrainerTierSource requireActiveTier(String code) {
        ReadPtPort.TrainerTierSource tier = readPort.findTierByCode(code)
                .orElseThrow(() -> DomainException.validation(
                        "trainerTierCode not found: " + code
                ));
        if (tier.status() != TrainerTierStatus.ACTIVE) {
            throw DomainException.validation("Trainer tier is inactive: " + tier.code());
        }
        return tier;
    }

    private BranchRef requireBranch(ReadPtPort.TrainerProfileSource trainer) {
        return branchDirectory.findRefById(trainer.branchId())
                .orElseThrow(() -> DomainException.conflict(
                        "Trainer branch no longer exists: " + trainer.code()
                ));
    }

    private TrainerProfileDetail reload(String code) {
        return assembler.toDetail(requireTrainer(code));
    }

    private void recordEvent(long trainerId, String trainerCode, String eventType) {
        outboxRecorder.record(
                "trainer_profile",
                trainerId,
                eventType,
                Map.of(
                        "eventVersion", 1,
                        "trainerCode", trainerCode,
                        "occurredAt", OffsetDateTime.now(clock).toString()
                )
        );
    }
}
