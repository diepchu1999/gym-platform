package com.gym.groupclass.application.service;

import com.gym.booking.api.BookingDirectory;
import com.gym.booking.api.BookingOwnedActionRequest;
import com.gym.booking.api.BookingOwnedLifecycle;
import com.gym.booking.api.BookingRef;
import com.gym.branch.api.BranchDirectory;
import com.gym.branch.api.BranchRef;
import com.gym.groupclass.application.command.MarkClassAttendanceCommand;
import com.gym.groupclass.application.port.in.ListClassBookingsUseCase;
import com.gym.groupclass.application.port.in.ManageClassAttendanceUseCase;
import com.gym.groupclass.application.port.out.ReadGroupClassPort;
import com.gym.groupclass.application.query.ListClassBookingsQuery;
import com.gym.groupclass.application.view.ClassBookingDetail;
import com.gym.groupclass.domain.ClassAttendanceAction;
import com.gym.identity.api.RoleDirectory;
import com.gym.identity.api.RoleRef;
import com.gym.messaging.api.OutboxRecorder;
import com.gym.security.api.BranchAuthorizationService;
import com.gym.security.api.BranchPermissionGrant;
import com.gym.security.api.SecurityPermission;
import com.gym.shared.error.DomainException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

@Service
class ClassAttendanceService implements ManageClassAttendanceUseCase,
        ListClassBookingsUseCase {
    private static final String BOOKING_TYPE = "GROUP_CLASS";
    private static final String INSTRUCTOR_ROLE = "CLASS_INSTRUCTOR";

    private final ReadGroupClassPort readPort;
    private final BookingDirectory bookingDirectory;
    private final BookingOwnedLifecycle bookingLifecycle;
    private final BranchDirectory branchDirectory;
    private final RoleDirectory roleDirectory;
    private final BranchAuthorizationService authorizationService;
    private final ClassBookingDetailAssembler assembler;
    private final OutboxRecorder outboxRecorder;
    private final Clock clock;

    ClassAttendanceService(
            ReadGroupClassPort readPort,
            BookingDirectory bookingDirectory,
            BookingOwnedLifecycle bookingLifecycle,
            BranchDirectory branchDirectory,
            RoleDirectory roleDirectory,
            BranchAuthorizationService authorizationService,
            ClassBookingDetailAssembler assembler,
            OutboxRecorder outboxRecorder,
            Clock clock
    ) {
        this.readPort = readPort;
        this.bookingDirectory = bookingDirectory;
        this.bookingLifecycle = bookingLifecycle;
        this.branchDirectory = branchDirectory;
        this.roleDirectory = roleDirectory;
        this.authorizationService = authorizationService;
        this.assembler = assembler;
        this.outboxRecorder = outboxRecorder;
        this.clock = clock;
    }

    @Override
    @Transactional
    public ClassBookingDetail handle(MarkClassAttendanceCommand command) {
        BookingRef booking = bookingDirectory.findRefByCode(command.bookingCode())
                .orElseThrow(() -> DomainException.notFound(
                        "Booking not found: " + command.bookingCode()
                ));
        ReadGroupClassPort.ClassBookingSource classBooking =
                readPort.findClassBookingByBookingId(booking.id())
                        .orElseThrow(() -> DomainException.validation(
                                "Booking is not owned by the group-class module"
                        ));
        ReadGroupClassPort.ClassSessionSource session = requireSession(
                classBooking.sessionCode()
        );
        BranchPermissionGrant grant = requireAttendanceAccess(
                session,
                command.keycloakUserId()
        );
        BookingRef transitioned = switch (command.action()) {
            case CHECK_IN -> bookingLifecycle.checkIn(ownedRequest(booking, grant));
            case NO_SHOW -> bookingLifecycle.markNoShow(ownedRequest(booking, grant));
        };
        recordAttendance(
                classBooking.id(),
                transitioned.code(),
                session.code(),
                command.action(),
                grant.staff().employeeCode()
        );
        return assembler.toDetail(classBooking);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ClassBookingDetail> handle(ListClassBookingsQuery query) {
        ReadGroupClassPort.ClassSessionSource session = requireSession(query.sessionCode());
        requireAttendanceAccess(session, query.keycloakUserId());
        return assembler.toDetails(readPort.listClassBookingsBySessionId(session.id()));
    }

    private BranchPermissionGrant requireAttendanceAccess(
            ReadGroupClassPort.ClassSessionSource session,
            String keycloakUserId
    ) {
        BranchRef branch = branchDirectory.findRefById(session.branchId())
                .orElseThrow(() -> DomainException.conflict(
                        "Class session branch no longer exists: " + session.code()
                ));
        BranchPermissionGrant grant = authorizationService.requireBranchPermissionGrant(
                keycloakUserId,
                branch.code(),
                SecurityPermission.CLASS_ATTENDANCE_MANAGE
        );
        RoleRef instructorRole = roleDirectory.findRefByCode(INSTRUCTOR_ROLE)
                .orElseThrow(() -> DomainException.conflict(
                        "Required role is missing: " + INSTRUCTOR_ROLE
                ));
        if (grant.isGrantedOnlyBy(instructorRole.id())
                && grant.staff().id() != session.instructorId()) {
            throw DomainException.forbidden(
                    "Class instructors may manage attendance only for their own sessions"
            );
        }
        return grant;
    }

    private ReadGroupClassPort.ClassSessionSource requireSession(String sessionCode) {
        return readPort.findSessionByCode(sessionCode)
                .orElseThrow(() -> DomainException.conflict(
                        "Class session no longer exists: " + sessionCode
                ));
    }

    private static BookingOwnedActionRequest ownedRequest(
            BookingRef booking,
            BranchPermissionGrant grant
    ) {
        return new BookingOwnedActionRequest(
                booking.code(),
                BOOKING_TYPE,
                grant.staff().id()
        );
    }

    private void recordAttendance(
            long classBookingId,
            String bookingCode,
            String sessionCode,
            ClassAttendanceAction action,
            String actorEmployeeCode
    ) {
        outboxRecorder.record(
                "class_booking",
                classBookingId,
                "ClassAttendanceRecorded",
                Map.of(
                        "eventVersion", 1,
                        "bookingCode", bookingCode,
                        "classSessionCode", sessionCode,
                        "attendanceAction", action.name(),
                        "actorEmployeeCode", actorEmployeeCode,
                        "recordedAt", OffsetDateTime.now(clock).toString()
                )
        );
    }
}
