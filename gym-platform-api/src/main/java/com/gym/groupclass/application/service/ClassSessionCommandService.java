package com.gym.groupclass.application.service;

import com.gym.branch.api.BranchDirectory;
import com.gym.branch.api.BranchRef;
import com.gym.branch.api.BranchRoomDirectory;
import com.gym.branch.api.BranchRoomRef;
import com.gym.groupclass.application.command.ClassSessionActionCommand;
import com.gym.groupclass.application.command.CreateClassSessionCommand;
import com.gym.groupclass.application.port.in.CreateClassSessionUseCase;
import com.gym.groupclass.application.port.in.ManageClassSessionLifecycleUseCase;
import com.gym.groupclass.application.port.out.ReadGroupClassPort;
import com.gym.groupclass.application.port.out.WriteGroupClassPort;
import com.gym.groupclass.application.view.ClassSessionDetail;
import com.gym.groupclass.domain.ClassSessionTransitionPolicy;
import com.gym.identity.api.RoleDirectory;
import com.gym.identity.api.RoleRef;
import com.gym.messaging.api.OutboxRecorder;
import com.gym.security.api.BranchAuthorizationService;
import com.gym.security.api.SecurityPermission;
import com.gym.shared.error.DomainException;
import com.gym.shared.persistence.SqlErrors;
import com.gym.staff.api.StaffDirectory;
import com.gym.staff.api.StaffPrincipalRef;
import com.gym.staff.api.StaffRef;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.Map;

@Service
class ClassSessionCommandService implements CreateClassSessionUseCase,
        ManageClassSessionLifecycleUseCase {
    private static final String CLASS_ROOM = "CLASS_ROOM";
    private static final String AVAILABLE = "AVAILABLE";
    private static final String CLASS_INSTRUCTOR = "CLASS_INSTRUCTOR";

    private final ReadGroupClassPort readPort;
    private final WriteGroupClassPort writePort;
    private final BranchDirectory branchDirectory;
    private final BranchRoomDirectory roomDirectory;
    private final StaffDirectory staffDirectory;
    private final RoleDirectory roleDirectory;
    private final BranchAuthorizationService authorizationService;
    private final ClassSessionDetailAssembler assembler;
    private final ClassBookingCancellationService bookingCancellationService;
    private final OutboxRecorder outboxRecorder;
    private final Clock clock;

    ClassSessionCommandService(
            ReadGroupClassPort readPort,
            WriteGroupClassPort writePort,
            BranchDirectory branchDirectory,
            BranchRoomDirectory roomDirectory,
            StaffDirectory staffDirectory,
            RoleDirectory roleDirectory,
            BranchAuthorizationService authorizationService,
            ClassSessionDetailAssembler assembler,
            ClassBookingCancellationService bookingCancellationService,
            OutboxRecorder outboxRecorder,
            Clock clock
    ) {
        this.readPort = readPort;
        this.writePort = writePort;
        this.branchDirectory = branchDirectory;
        this.roomDirectory = roomDirectory;
        this.staffDirectory = staffDirectory;
        this.roleDirectory = roleDirectory;
        this.authorizationService = authorizationService;
        this.assembler = assembler;
        this.bookingCancellationService = bookingCancellationService;
        this.outboxRecorder = outboxRecorder;
        this.clock = clock;
    }

    @Override
    @Transactional
    public ClassSessionDetail handle(CreateClassSessionCommand command) {
        BranchRef branch = requireActiveBranch(command.branchCode());
        StaffPrincipalRef actor = authorizationService.requireBranchPermission(
                command.keycloakUserId(),
                branch.code(),
                SecurityPermission.CLASS_SCHEDULE_MANAGE
        );
        ReadGroupClassPort.ClassTypeSource type = readPort.findTypeByCode(command.classTypeCode())
                .orElseThrow(() -> DomainException.validation(
                        "classTypeCode not found: " + command.classTypeCode()
                ));
        BranchRoomRef room = requireUsableClassRoom(
                branch,
                command.roomCode(),
                command.capacity()
        );
        StaffRef instructor = requireInstructor(
                command.instructorEmployeeCode(),
                branch.id()
        );

        WriteGroupClassPort.InsertedClassSession inserted;
        try {
            inserted = writePort.insertSession(new WriteGroupClassPort.NewClassSession(
                    type.id(),
                    branch.id(),
                    room.id(),
                    instructor.id(),
                    command.period(),
                    command.capacity()
            ));
        } catch (DataIntegrityViolationException exception) {
            throw translateScheduleConflict(exception);
        }
        recordEvent(inserted.id(), inserted.code(), "ClassSessionScheduled", actor);
        return reload(inserted.code());
    }

    @Override
    @Transactional
    public ClassSessionDetail open(ClassSessionActionCommand command) {
        return transition(command, SessionAction.OPEN);
    }

    @Override
    @Transactional
    public ClassSessionDetail start(ClassSessionActionCommand command) {
        return transition(command, SessionAction.START);
    }

    @Override
    @Transactional
    public ClassSessionDetail complete(ClassSessionActionCommand command) {
        return transition(command, SessionAction.COMPLETE);
    }

    @Override
    @Transactional
    public ClassSessionDetail cancel(ClassSessionActionCommand command) {
        return transition(command, SessionAction.CANCEL);
    }

    private ClassSessionDetail transition(
            ClassSessionActionCommand command,
            SessionAction action
    ) {
        ReadGroupClassPort.ClassSessionSource session = requireSession(command.sessionCode());
        BranchRef branch = branchDirectory.findRefById(session.branchId())
                .orElseThrow(() -> DomainException.conflict(
                        "Class session branch no longer exists: " + session.code()
                ));
        StaffPrincipalRef actor = authorizationService.requireBranchPermission(
                command.keycloakUserId(),
                branch.code(),
                SecurityPermission.CLASS_SCHEDULE_MANAGE
        );
        int updated = switch (action) {
            case OPEN -> {
                ClassSessionTransitionPolicy.requireCanOpen(session.status());
                yield writePort.openSession(session.code());
            }
            case START -> {
                ClassSessionTransitionPolicy.requireCanStart(session.status());
                yield writePort.startSession(session.code());
            }
            case COMPLETE -> {
                ClassSessionTransitionPolicy.requireCanComplete(session.status());
                yield writePort.completeSession(session.code());
            }
            case CANCEL -> {
                ClassSessionTransitionPolicy.requireCanCancel(session.status());
                bookingCancellationService.cancelSessionBookings(session, actor);
                yield writePort.cancelEmptySession(session.code());
            }
        };
        if (updated == 0) {
            throw DomainException.conflict(
                    "Class session was concurrently modified: " + session.code()
            );
        }
        recordEvent(session.id(), session.code(), action.eventType, actor);
        return reload(session.code());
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

    private BranchRoomRef requireUsableClassRoom(
            BranchRef branch,
            String roomCode,
            int classCapacity
    ) {
        BranchRoomRef room = roomDirectory.findRefByBranchAndCode(branch.code(), roomCode)
                .orElseThrow(() -> DomainException.validation(
                        "roomCode not found at branch " + branch.code() + ": " + roomCode
                ));
        if (!CLASS_ROOM.equals(room.roomType())) {
            throw DomainException.validation(
                    "Room is not a CLASS_ROOM: " + room.code()
            );
        }
        if (!AVAILABLE.equals(room.status())) {
            throw DomainException.validation(
                    "Class room is not available: " + room.code()
            );
        }
        if (room.capacity() != null && classCapacity > room.capacity()) {
            throw DomainException.validation(
                    "Class capacity " + classCapacity
                            + " exceeds declared room capacity " + room.capacity()
                            + " for room " + room.code()
                            + ". Update the room capacity if the room really holds more."
            );
        }
        return room;
    }

    private StaffRef requireInstructor(String employeeCode, long branchId) {
        RoleRef role = roleDirectory.findRefByCode(CLASS_INSTRUCTOR)
                .orElseThrow(() -> DomainException.conflict(
                        "Required role is missing: " + CLASS_INSTRUCTOR
                ));
        return staffDirectory.findActiveAssignedByEmployeeCode(
                        employeeCode,
                        branchId,
                        role.id()
                )
                .orElseThrow(() -> DomainException.validation(
                        "Instructor is not active with CLASS_INSTRUCTOR assignment at branch: "
                                + employeeCode
                ));
    }

    private ReadGroupClassPort.ClassSessionSource requireSession(String code) {
        return readPort.findSessionByCode(code)
                .orElseThrow(() -> DomainException.notFound(
                        "Class session not found: " + code
                ));
    }

    private ClassSessionDetail reload(String code) {
        return assembler.toDetail(readPort.findSessionByCode(code)
                .orElseThrow(() -> DomainException.notFound(
                        "Class session could not be reloaded: " + code
                )));
    }

    private void recordEvent(
            long sessionId,
            String sessionCode,
            String eventType,
            StaffPrincipalRef actor
    ) {
        outboxRecorder.record(
                "class_session",
                sessionId,
                eventType,
                Map.of(
                        "eventVersion", 1,
                        "classSessionCode", sessionCode,
                        "actorEmployeeCode", actor.employeeCode(),
                        "occurredAt", OffsetDateTime.now(clock).toString()
                )
        );
    }

    private static DomainException translateScheduleConflict(
            DataIntegrityViolationException exception
    ) {
        if (SqlErrors.mentionsConstraint(exception, "ex_class_room")) {
            return DomainException.conflict(
                    "Class room already has an overlapping session"
            );
        }
        if (SqlErrors.mentionsConstraint(exception, "ex_class_instructor")) {
            return DomainException.conflict(
                    "Instructor already has an overlapping class session"
            );
        }
        throw exception;
    }

    private enum SessionAction {
        OPEN("ClassSessionOpened"),
        START("ClassSessionStarted"),
        COMPLETE("ClassSessionCompleted"),
        CANCEL("ClassSessionCancelled");

        private final String eventType;

        SessionAction(String eventType) {
            this.eventType = eventType;
        }
    }
}
