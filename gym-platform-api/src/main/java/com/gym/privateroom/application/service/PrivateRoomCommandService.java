package com.gym.privateroom.application.service;

import com.gym.branch.api.BranchDirectory;
import com.gym.branch.api.BranchRef;
import com.gym.branch.api.BranchRoomDirectory;
import com.gym.branch.api.BranchRoomRef;
import com.gym.messaging.api.OutboxRecorder;
import com.gym.privateroom.application.command.CreatePrivateRoomCommand;
import com.gym.privateroom.application.command.PrivateRoomActionCommand;
import com.gym.privateroom.application.command.UpdatePrivateRoomCommand;
import com.gym.privateroom.application.port.in.ManagePrivateRoomUseCase;
import com.gym.privateroom.application.port.out.ReadPrivateRoomPort;
import com.gym.privateroom.application.port.out.WritePrivateRoomPort;
import com.gym.privateroom.application.view.PrivateRoomDetail;
import com.gym.privateroom.domain.PrivateRoomStatus;
import com.gym.privateroom.domain.PrivateRoomStatusPolicy;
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
class PrivateRoomCommandService implements ManagePrivateRoomUseCase {
    private static final String PHYSICAL_ROOM_UNIQUE_CONSTRAINT =
            "ux_private_room_physical_room";
    private static final String PRIVATE_ROOM_TYPE = "PRIVATE_ROOM";

    private final ReadPrivateRoomPort readPort;
    private final WritePrivateRoomPort writePort;
    private final BranchDirectory branchDirectory;
    private final BranchRoomDirectory branchRoomDirectory;
    private final BranchAuthorizationService authorizationService;
    private final OutboxRecorder outboxRecorder;
    private final Clock clock;

    PrivateRoomCommandService(
            ReadPrivateRoomPort readPort,
            WritePrivateRoomPort writePort,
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
    public PrivateRoomDetail create(CreatePrivateRoomCommand command) {
        BranchRef branch = requireActiveBranch(command.branchCode());
        authorizationService.requireBranchPermission(
                command.keycloakUserId(),
                branch.code(),
                SecurityPermission.PRIVATE_ROOM_MANAGE
        );
        BranchRoomRef physicalRoom = requirePhysicalPrivateRoom(
                branch,
                command.branchRoomCode()
        );

        WritePrivateRoomPort.InsertedPrivateRoom inserted;
        try {
            inserted = writePort.insert(new WritePrivateRoomPort.NewPrivateRoom(
                    branch.id(),
                    physicalRoom.id(),
                    command.name(),
                    command.capacity(),
                    command.hourlyPrice(),
                    command.currency()
            ));
        } catch (DataIntegrityViolationException exception) {
            if (SqlErrors.mentionsConstraint(exception, PHYSICAL_ROOM_UNIQUE_CONSTRAINT)) {
                throw DomainException.conflict(
                        "Physical room is already registered as a private room: "
                                + physicalRoom.code()
                );
            }
            throw exception;
        }
        recordEvent(inserted.id(), inserted.code(), "PrivateRoomCreated");
        return reload(inserted.code(), branch, physicalRoom);
    }

    @Override
    @Transactional
    public PrivateRoomDetail update(UpdatePrivateRoomCommand command) {
        ReadPrivateRoomPort.PrivateRoomSource room = requireRoom(command.privateRoomCode());
        BranchRef branch = requireBranch(room);
        authorizationService.requireBranchPermission(
                command.keycloakUserId(),
                branch.code(),
                SecurityPermission.PRIVATE_ROOM_MANAGE
        );
        if (writePort.update(new WritePrivateRoomPort.PrivateRoomUpdate(
                room.id(),
                command.name(),
                command.capacity(),
                command.hourlyPrice(),
                command.currency()
        )) == 0) {
            throw DomainException.conflict(
                    "Private room was concurrently removed: " + room.code()
            );
        }
        recordEvent(room.id(), room.code(), "PrivateRoomUpdated");
        return reload(room.code(), branch, requirePhysicalRoom(room));
    }

    @Override
    @Transactional
    public PrivateRoomDetail enterMaintenance(PrivateRoomActionCommand command) {
        return changeStatus(
                command,
                SecurityPermission.PRIVATE_ROOM_MANAGE,
                PrivateRoomStatus.MAINTENANCE,
                PrivateRoomStatusPolicy::requireCanEnterMaintenance,
                "PrivateRoomMaintenanceStarted"
        );
    }

    @Override
    @Transactional
    public PrivateRoomDetail close(PrivateRoomActionCommand command) {
        return changeStatus(
                command,
                SecurityPermission.PRIVATE_ROOM_MANAGE,
                PrivateRoomStatus.CLOSED,
                PrivateRoomStatusPolicy::requireCanClose,
                "PrivateRoomClosed"
        );
    }

    @Override
    @Transactional
    public PrivateRoomDetail reopen(PrivateRoomActionCommand command) {
        return changeStatus(
                command,
                SecurityPermission.PRIVATE_ROOM_MANAGE,
                PrivateRoomStatus.AVAILABLE,
                PrivateRoomStatusPolicy::requireCanReopen,
                "PrivateRoomReopened"
        );
    }

    @Override
    @Transactional
    public PrivateRoomDetail completeCleaning(PrivateRoomActionCommand command) {
        return changeStatus(
                command,
                SecurityPermission.PRIVATE_ROOM_CLEANING_COMPLETE,
                PrivateRoomStatus.AVAILABLE,
                PrivateRoomStatusPolicy::requireCanCompleteCleaning,
                "PrivateRoomCleaningCompleted"
        );
    }

    private PrivateRoomDetail changeStatus(
            PrivateRoomActionCommand command,
            SecurityPermission permission,
            PrivateRoomStatus target,
            Consumer<PrivateRoomStatus> policy,
            String eventType
    ) {
        ReadPrivateRoomPort.PrivateRoomSource room = requireRoom(command.privateRoomCode());
        BranchRef branch = requireBranch(room);
        authorizationService.requireBranchPermission(
                command.keycloakUserId(),
                branch.code(),
                permission
        );
        policy.accept(room.status());
        if (writePort.updateStatus(room.id(), room.status(), target) == 0) {
            throw DomainException.conflict(
                    "Private room status changed concurrently: " + room.code()
            );
        }
        recordEvent(room.id(), room.code(), eventType);
        return reload(room.code(), branch, requirePhysicalRoom(room));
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

    private BranchRef requireBranch(ReadPrivateRoomPort.PrivateRoomSource room) {
        return branchDirectory.findRefById(room.branchId())
                .orElseThrow(() -> DomainException.conflict(
                        "Private-room branch no longer exists: " + room.code()
                ));
    }

    private BranchRoomRef requirePhysicalPrivateRoom(BranchRef branch, String roomCode) {
        BranchRoomRef room = branchRoomDirectory.findRefByBranchAndCode(
                        branch.code(),
                        roomCode
                )
                .orElseThrow(() -> DomainException.validation(
                        "branchRoomCode not found at branch " + branch.code() + ": " + roomCode
                ));
        if (room.branchId() != branch.id()) {
            throw DomainException.conflict(
                    "Physical room belongs to a different branch: " + room.code()
            );
        }
        if (!PRIVATE_ROOM_TYPE.equals(room.roomType())) {
            throw DomainException.validation(
                    "Physical room must have roomType PRIVATE_ROOM: " + room.code()
            );
        }
        return room;
    }

    private BranchRoomRef requirePhysicalRoom(ReadPrivateRoomPort.PrivateRoomSource room) {
        return branchRoomDirectory.findRoomRefsByIds(List.of(room.branchRoomId()))
                .stream()
                .findFirst()
                .filter(value -> value.id() == room.branchRoomId())
                .orElseThrow(() -> DomainException.conflict(
                        "Physical room no longer exists for private room: " + room.code()
                ));
    }

    private ReadPrivateRoomPort.PrivateRoomSource requireRoom(String code) {
        return readPort.findByCode(code)
                .orElseThrow(() -> DomainException.notFound(
                        "Private room not found: " + code
                ));
    }

    private PrivateRoomDetail reload(
            String code,
            BranchRef branch,
            BranchRoomRef physicalRoom
    ) {
        return PrivateRoomAssembler.toDetail(requireRoom(code), branch, physicalRoom);
    }

    private void recordEvent(long roomId, String roomCode, String eventType) {
        outboxRecorder.record(
                "private_room",
                roomId,
                eventType,
                Map.of(
                        "eventVersion", 1,
                        "privateRoomCode", roomCode,
                        "occurredAt", OffsetDateTime.now(clock).toString()
                )
        );
    }
}
