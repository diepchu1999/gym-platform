package com.gym.massage.application.service;

import com.gym.branch.api.BranchDirectory;
import com.gym.branch.api.BranchRef;
import com.gym.branch.api.BranchRoomDirectory;
import com.gym.branch.api.BranchRoomRef;
import com.gym.massage.application.command.CreateMassageRoomCommand;
import com.gym.massage.application.command.MassageRoomActionCommand;
import com.gym.massage.application.command.UpdateMassageRoomCommand;
import com.gym.massage.application.port.in.ManageMassageRoomUseCase;
import com.gym.massage.application.port.out.ReadMassagePort;
import com.gym.massage.application.port.out.WriteMassagePort;
import com.gym.massage.application.view.MassageRoomDetail;
import com.gym.massage.domain.MassageRoomStatus;
import com.gym.massage.domain.MassageRoomStatusPolicy;
import com.gym.messaging.api.OutboxRecorder;
import com.gym.security.api.BranchAuthorizationService;
import com.gym.security.api.SecurityPermission;
import com.gym.shared.error.DomainException;
import com.gym.shared.persistence.SqlErrors;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

@Service
class MassageRoomCommandService implements ManageMassageRoomUseCase {
    private static final String MASSAGE_ROOM = "MASSAGE_ROOM";
    private static final String AVAILABLE = "AVAILABLE";
    private static final String PHYSICAL_ROOM_CONSTRAINT =
            "ux_massage_room_physical_room";

    private final ReadMassagePort readPort;
    private final WriteMassagePort writePort;
    private final BranchDirectory branchDirectory;
    private final BranchRoomDirectory branchRoomDirectory;
    private final BranchAuthorizationService authorizationService;
    private final OutboxRecorder outboxRecorder;
    private final Clock clock;

    MassageRoomCommandService(
            ReadMassagePort readPort,
            WriteMassagePort writePort,
            BranchDirectory branchDirectory,
            BranchRoomDirectory branchRoomDirectory,
            BranchAuthorizationService authorizationService,
            OutboxRecorder outboxRecorder,
            Clock clock
    ) {
        this.readPort = readPort;
        this.writePort = writePort;
        this.branchDirectory = branchDirectory;
        this.branchRoomDirectory = branchRoomDirectory;
        this.authorizationService = authorizationService;
        this.outboxRecorder = outboxRecorder;
        this.clock = clock;
    }

    @Override
    @Transactional
    public MassageRoomDetail create(CreateMassageRoomCommand command) {
        BranchRef branch = requireActiveBranch(command.branchCode());
        requireManage(command.keycloakUserId(), branch);
        BranchRoomRef physicalRoom = requireAssignablePhysicalRoom(
                branch,
                command.branchRoomCode()
        );
        try {
            WriteMassagePort.InsertedMassageRoom inserted = writePort.insertRoom(
                    new WriteMassagePort.NewMassageRoom(
                            branch.id(),
                            physicalRoom.id(),
                            command.name()
                    )
            );
            recordEvent(inserted.id(), inserted.code(), "MassageRoomCreated");
            return reload(inserted.code(), branch, physicalRoom);
        } catch (DataIntegrityViolationException exception) {
            if (SqlErrors.mentionsConstraint(exception, PHYSICAL_ROOM_CONSTRAINT)) {
                throw DomainException.conflict(
                        "Physical room is already registered as a massage room: "
                                + physicalRoom.code()
                );
            }
            throw exception;
        }
    }

    @Override
    @Transactional
    public MassageRoomDetail update(UpdateMassageRoomCommand command) {
        ReadMassagePort.MassageRoomSource room = requireRoom(command.roomCode());
        BranchRef branch = requireBranch(room);
        requireManage(command.keycloakUserId(), branch);
        if (writePort.updateRoom(room.id(), command.name()) == 0) {
            throw DomainException.conflict(
                    "Massage room was concurrently removed: " + room.code()
            );
        }
        recordEvent(room.id(), room.code(), "MassageRoomUpdated");
        return reload(room.code(), branch, requirePhysicalRoom(room));
    }

    @Override
    @Transactional
    public MassageRoomDetail enterMaintenance(MassageRoomActionCommand command) {
        return changeStatus(
                command,
                MassageRoomStatus.MAINTENANCE,
                MassageRoomStatusPolicy::requireCanEnterMaintenance,
                "MassageRoomMaintenanceStarted"
        );
    }

    @Override
    @Transactional
    public MassageRoomDetail close(MassageRoomActionCommand command) {
        return changeStatus(
                command,
                MassageRoomStatus.CLOSED,
                MassageRoomStatusPolicy::requireCanClose,
                "MassageRoomClosed"
        );
    }

    @Override
    @Transactional
    public MassageRoomDetail reopen(MassageRoomActionCommand command) {
        return changeStatus(
                command,
                MassageRoomStatus.AVAILABLE,
                MassageRoomStatusPolicy::requireCanReopen,
                "MassageRoomReopened"
        );
    }

    @Override
    @Transactional
    public MassageRoomDetail completeCleaning(MassageRoomActionCommand command) {
        return changeStatus(
                command,
                MassageRoomStatus.AVAILABLE,
                MassageRoomStatusPolicy::requireCanCompleteCleaning,
                "MassageRoomCleaningCompleted"
        );
    }

    private MassageRoomDetail changeStatus(
            MassageRoomActionCommand command,
            MassageRoomStatus target,
            Consumer<MassageRoomStatus> policy,
            String eventType
    ) {
        ReadMassagePort.MassageRoomSource room = requireRoom(command.roomCode());
        BranchRef branch = requireBranch(room);
        requireManage(command.keycloakUserId(), branch);
        policy.accept(room.status());
        if (writePort.updateRoomStatus(room.id(), room.status(), target) == 0) {
            throw DomainException.conflict(
                    "Massage room status changed concurrently: " + room.code()
            );
        }
        recordEvent(room.id(), room.code(), eventType);
        return reload(room.code(), branch, requirePhysicalRoom(room));
    }

    private BranchRef requireActiveBranch(String code) {
        BranchRef branch = branchDirectory.findRefByCode(code)
                .orElseThrow(() -> DomainException.validation(
                        "branchCode not found: " + code
                ));
        if (!branch.active()) {
            throw DomainException.validation("Branch is inactive: " + branch.code());
        }
        return branch;
    }

    private BranchRoomRef requireAssignablePhysicalRoom(BranchRef branch, String code) {
        BranchRoomRef room = branchRoomDirectory.findRefByBranchAndCode(branch.code(), code)
                .orElseThrow(() -> DomainException.validation(
                        "branchRoomCode not found at branch " + branch.code() + ": " + code
                ));
        if (room.branchId() != branch.id()) {
            throw DomainException.conflict(
                    "Physical room belongs to a different branch: " + room.code()
            );
        }
        if (!MASSAGE_ROOM.equals(room.roomType())) {
            throw DomainException.validation(
                    "Physical room must have roomType MASSAGE_ROOM: " + room.code()
            );
        }
        if (!AVAILABLE.equals(room.status())) {
            throw DomainException.validation(
                    "Physical massage room must be AVAILABLE before assignment: "
                            + room.code()
            );
        }
        return room;
    }

    private void requireManage(String keycloakUserId, BranchRef branch) {
        authorizationService.requireBranchPermission(
                keycloakUserId,
                branch.code(),
                SecurityPermission.MASSAGE_SCHEDULE_MANAGE
        );
    }

    private ReadMassagePort.MassageRoomSource requireRoom(String code) {
        return readPort.findRoomByCode(code)
                .orElseThrow(() -> DomainException.notFound(
                        "Massage room not found: " + code
                ));
    }

    private BranchRef requireBranch(ReadMassagePort.MassageRoomSource room) {
        return branchDirectory.findRefById(room.branchId())
                .orElseThrow(() -> DomainException.conflict(
                        "Massage-room branch no longer exists: " + room.code()
                ));
    }

    private BranchRoomRef requirePhysicalRoom(ReadMassagePort.MassageRoomSource room) {
        return branchRoomDirectory.findRoomRefsByIds(List.of(room.branchRoomId()))
                .stream()
                .findFirst()
                .filter(value -> value.id() == room.branchRoomId())
                .orElseThrow(() -> DomainException.conflict(
                        "Physical room no longer exists for massage room: " + room.code()
                ));
    }

    private MassageRoomDetail reload(
            String code,
            BranchRef branch,
            BranchRoomRef physicalRoom
    ) {
        return MassageAssemblers.room(requireRoom(code), branch, physicalRoom);
    }

    private void recordEvent(long id, String code, String eventType) {
        outboxRecorder.record(
                "massage_room",
                id,
                eventType,
                Map.of(
                        "eventVersion", 1,
                        "massageRoomCode", code,
                        "occurredAt", OffsetDateTime.now(clock).toString()
                )
        );
    }
}
