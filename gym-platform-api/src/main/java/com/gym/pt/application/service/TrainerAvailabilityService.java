package com.gym.pt.application.service;

import com.gym.branch.api.BranchDirectory;
import com.gym.branch.api.BranchRef;
import com.gym.messaging.api.OutboxRecorder;
import com.gym.pt.application.command.ReplaceOwnTrainerAvailabilityCommand;
import com.gym.pt.application.command.ReplaceTrainerAvailabilityCommand;
import com.gym.pt.application.port.in.GetTrainerAvailabilityUseCase;
import com.gym.pt.application.port.in.ManageTrainerAvailabilityUseCase;
import com.gym.pt.application.port.out.ReadPtPort;
import com.gym.pt.application.port.out.WritePtPort;
import com.gym.pt.application.query.GetTrainerAvailabilityQuery;
import com.gym.pt.application.view.TrainerAvailabilityDetail;
import com.gym.pt.domain.TrainerAvailabilityWindow;
import com.gym.security.api.BranchAuthorizationService;
import com.gym.security.api.SecurityPermission;
import com.gym.shared.error.DomainException;
import com.gym.staff.api.StaffPrincipalRef;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

@Service
class TrainerAvailabilityService implements ManageTrainerAvailabilityUseCase,
        GetTrainerAvailabilityUseCase {
    private final ReadPtPort readPort;
    private final WritePtPort writePort;
    private final BranchDirectory branchDirectory;
    private final BranchAuthorizationService authorizationService;
    private final OutboxRecorder outboxRecorder;
    private final Clock clock;

    TrainerAvailabilityService(
            ReadPtPort readPort,
            WritePtPort writePort,
            BranchDirectory branchDirectory,
            BranchAuthorizationService authorizationService,
            OutboxRecorder outboxRecorder,
            Clock clock
    ) {
        this.readPort = readPort;
        this.writePort = writePort;
        this.branchDirectory = branchDirectory;
        this.authorizationService = authorizationService;
        this.outboxRecorder = outboxRecorder;
        this.clock = clock;
    }

    @Override
    @Transactional
    public TrainerAvailabilityDetail replace(ReplaceTrainerAvailabilityCommand command) {
        ReadPtPort.TrainerProfileSource trainer = requireTrainer(command.trainerCode());
        BranchRef branch = requireBranch(trainer);
        authorizationService.requireBranchPermission(
                command.keycloakUserId(),
                branch.code(),
                SecurityPermission.PT_SCHEDULE_MANAGE
        );
        replaceLocked(trainer, command.availability());
        return toDetail(trainer);
    }

    @Override
    @Transactional
    public TrainerAvailabilityDetail replaceOwn(
            ReplaceOwnTrainerAvailabilityCommand command
    ) {
        StaffPrincipalRef staff = authorizationService.resolveStaffPrincipal(
                command.keycloakUserId()
        );
        ReadPtPort.TrainerProfileSource trainer = requireOwnTrainer(
                staff,
                command.keycloakUserId()
        );
        replaceLocked(trainer, command.availability());
        return toDetail(trainer);
    }

    @Override
    @Transactional(readOnly = true)
    public TrainerAvailabilityDetail get(GetTrainerAvailabilityQuery query) {
        ReadPtPort.TrainerProfileSource trainer = requireTrainer(query.trainerCode());
        BranchRef branch = requireBranch(trainer);
        authorizationService.requireBranchPermission(
                query.keycloakUserId(),
                branch.code(),
                SecurityPermission.PT_VIEW
        );
        return toDetail(trainer);
    }

    @Override
    @Transactional(readOnly = true)
    public TrainerAvailabilityDetail getOwn(String keycloakUserId) {
        StaffPrincipalRef staff = authorizationService.resolveStaffPrincipal(keycloakUserId);
        return toDetail(requireOwnTrainer(staff, keycloakUserId));
    }

    private void replaceLocked(
            ReadPtPort.TrainerProfileSource trainer,
            List<TrainerAvailabilityWindow> availability
    ) {
        if (!writePort.lockTrainer(trainer.id())) {
            throw DomainException.conflict(
                    "Trainer profile was concurrently removed: " + trainer.code()
            );
        }
        writePort.replaceAvailability(trainer.id(), trainer.branchId(), availability);
        outboxRecorder.record(
                "trainer_profile",
                trainer.id(),
                "TrainerAvailabilityReplaced",
                Map.of(
                        "eventVersion", 1,
                        "trainerCode", trainer.code(),
                        "availabilityWindowCount", availability.size(),
                        "businessTimeZone",
                        TrainerAvailabilityWindow.BUSINESS_TIME_ZONE.getId(),
                        "occurredAt", OffsetDateTime.now(clock).toString()
                )
        );
    }

    private ReadPtPort.TrainerProfileSource requireOwnTrainer(
            StaffPrincipalRef staff,
            String keycloakUserId
    ) {
        ReadPtPort.TrainerProfileSource trainer = readPort.findTrainerByStaffId(staff.id())
                .orElseThrow(() -> DomainException.notFound(
                        "Trainer profile not found for current staff"
                ));
        BranchRef branch = requireBranch(trainer);
        StaffPrincipalRef authorized = authorizationService.requireBranchPermission(
                keycloakUserId,
                branch.code(),
                SecurityPermission.PT_MANAGE_OWN
        );
        if (authorized.id() != trainer.staffId() || staff.id() != trainer.staffId()) {
            throw DomainException.forbidden(
                    "Personal trainers may manage only their own availability"
            );
        }
        return trainer;
    }

    private ReadPtPort.TrainerProfileSource requireTrainer(String code) {
        return readPort.findTrainerByCode(code)
                .orElseThrow(() -> DomainException.notFound(
                        "Trainer profile not found: " + code
                ));
    }

    private BranchRef requireBranch(ReadPtPort.TrainerProfileSource trainer) {
        return branchDirectory.findRefById(trainer.branchId())
                .orElseThrow(() -> DomainException.conflict(
                        "Trainer branch no longer exists: " + trainer.code()
                ));
    }

    private TrainerAvailabilityDetail toDetail(
            ReadPtPort.TrainerProfileSource trainer
    ) {
        List<TrainerAvailabilityDetail.Window> windows = readPort
                .listAvailability(trainer.id())
                .stream()
                .map(source -> new TrainerAvailabilityDetail.Window(
                        source.dayOfWeek(),
                        source.startTime(),
                        source.endTime()
                ))
                .toList();
        return new TrainerAvailabilityDetail(
                trainer.code(),
                TrainerAvailabilityWindow.BUSINESS_TIME_ZONE.getId(),
                windows
        );
    }
}
