package com.gym.booking.application.service;

import com.gym.audit.api.AuditRecord;
import com.gym.audit.api.AuditRecorder;
import com.gym.booking.api.BookingCancellationRef;
import com.gym.booking.api.BookingOwnedActionRequest;
import com.gym.booking.api.BookingOwnedBatchCompletionRequest;
import com.gym.booking.api.BookingOwnedCancellationRequest;
import com.gym.booking.api.BookingOwnedLifecycle;
import com.gym.booking.api.BookingRef;
import com.gym.booking.application.command.BookingActionCommand;
import com.gym.booking.application.command.CancelBookingCommand;
import com.gym.booking.application.port.in.ManageBookingLifecycleUseCase;
import com.gym.booking.application.port.out.ReadBookingPort;
import com.gym.booking.application.port.out.WriteBookingLifecyclePort;
import com.gym.booking.application.port.out.WriteBookingPort;
import com.gym.booking.application.view.BookingActionDetail;
import com.gym.booking.application.view.BookingCancellationDetail;
import com.gym.booking.domain.Booking;
import com.gym.booking.domain.BookingActionRoutingPolicy;
import com.gym.booking.domain.BookingActorType;
import com.gym.booking.domain.BookingCancellationOrigin;
import com.gym.booking.domain.BookingCancellationPolicy;
import com.gym.booking.domain.BookingEventType;
import com.gym.booking.domain.BookingLifecyclePolicy;
import com.gym.booking.domain.BookingNoShowPolicy;
import com.gym.booking.domain.BookingStatus;
import com.gym.booking.domain.BookingType;
import com.gym.booking.domain.RestorationEligibility;
import com.gym.branch.api.BranchDirectory;
import com.gym.branch.api.BranchRef;
import com.gym.messaging.api.OutboxRecorder;
import com.gym.security.api.BranchAuthorizationService;
import com.gym.security.api.SecurityPermission;
import com.gym.shared.error.DomainException;
import com.gym.shared.validation.Enums;
import com.gym.shared.validation.Validations;
import com.gym.staff.api.StaffPrincipalRef;
import com.gym.staff.api.StaffDirectory;
import com.gym.staff.api.StaffRef;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
class BookingLifecycleCommandService implements ManageBookingLifecycleUseCase,
        BookingOwnedLifecycle {
    private static final int CANCELLATION_REASON_MAX_LENGTH = 2000;
    private final ReadBookingPort readBookingPort;
    private final WriteBookingLifecyclePort lifecyclePort;
    private final WriteBookingPort writeBookingPort;
    private final BranchDirectory branchDirectory;
    private final BranchAuthorizationService authorizationService;
    private final OutboxRecorder outboxRecorder;
    private final StaffDirectory staffDirectory;
    private final AuditRecorder auditRecorder;
    private final Clock clock;

    BookingLifecycleCommandService(
            ReadBookingPort readBookingPort,
            WriteBookingLifecyclePort lifecyclePort,
            WriteBookingPort writeBookingPort,
            BranchDirectory branchDirectory,
            BranchAuthorizationService authorizationService,
            OutboxRecorder outboxRecorder,
            StaffDirectory staffDirectory,
            AuditRecorder auditRecorder,
            Clock clock
    ) {
        this.readBookingPort = readBookingPort;
        this.lifecyclePort = lifecyclePort;
        this.writeBookingPort = writeBookingPort;
        this.branchDirectory = branchDirectory;
        this.authorizationService = authorizationService;
        this.outboxRecorder = outboxRecorder;
        this.staffDirectory = staffDirectory;
        this.auditRecorder = auditRecorder;
        this.clock = clock;
    }

    @Override
    @Transactional
    public BookingActionDetail checkIn(BookingActionCommand command) {
        AuthorizedBooking authorized = requireAuthorized(
                command.bookingCode(),
                command.keycloakUserId(),
                SecurityPermission.BOOKING_MANAGE
        );
        return checkIn(authorized.booking(), authorized.staff().id());
    }

    @Override
    @Transactional
    public BookingRef checkIn(BookingOwnedActionRequest request) {
        Booking booking = requireOwnedBooking(request);
        return toRef(checkIn(booking, request.staffActorId()), booking.id());
    }

    private BookingActionDetail checkIn(Booking booking, long staffActorId) {
        OffsetDateTime now = OffsetDateTime.now(clock);
        BookingLifecyclePolicy.requireCanCheckIn(booking, now);
        WriteBookingLifecyclePort.TransitionedBooking transitioned = lifecyclePort
                .markCheckedIn(booking.code(), booking.status())
                .orElseThrow(() -> concurrentTransition(booking.code()));
        recordStaffEvent(
                transitioned.id(),
                BookingEventType.CHECKED_IN,
                staffActorId,
                "Member checked in for booking"
        );
        return actionDetail(transitioned, now, booking.customerConfirmationDeadline());
    }

    @Override
    @Transactional
    public BookingActionDetail start(BookingActionCommand command) {
        AuthorizedBooking authorized = requireAuthorized(
                command.bookingCode(),
                command.keycloakUserId(),
                SecurityPermission.BOOKING_MANAGE
        );
        return start(authorized.booking(), authorized.staff().id());
    }

    @Override
    @Transactional
    public BookingRef start(BookingOwnedActionRequest request) {
        Booking booking = requireOwnedBooking(request);
        return toRef(start(booking, request.staffActorId()), booking.id());
    }

    private BookingActionDetail start(Booking booking, long staffActorId) {
        BookingLifecyclePolicy.requireCanStart(booking);
        OffsetDateTime now = OffsetDateTime.now(clock);
        WriteBookingLifecyclePort.TransitionedBooking transitioned = lifecyclePort
                .markInProgress(booking.code())
                .orElseThrow(() -> concurrentTransition(booking.code()));
        recordStaffEvent(
                transitioned.id(),
                BookingEventType.STARTED,
                staffActorId,
                "Booking service started"
        );
        return actionDetail(transitioned, now, null);
    }

    @Override
    @Transactional
    public BookingActionDetail complete(BookingActionCommand command) {
        AuthorizedBooking authorized = requireAuthorized(
                command.bookingCode(),
                command.keycloakUserId(),
                SecurityPermission.BOOKING_MANAGE
        );
        return complete(authorized.booking(), authorized.staff().id());
    }

    @Override
    @Transactional
    public BookingRef complete(BookingOwnedActionRequest request) {
        Booking booking = requireOwnedBooking(request);
        return toRef(complete(booking, request.staffActorId()), booking.id());
    }

    @Override
    @Transactional
    public int completeCheckedInBatch(BookingOwnedBatchCompletionRequest request) {
        BookingType bookingType = Enums.parseStrict(
                BookingType.class,
                "expectedBookingType",
                request.expectedBookingType()
        );
        List<String> bookingCodes = request.bookingCodes().stream()
                .map(code -> Validations.requireText(code, "bookingCode"))
                .distinct()
                .toList();
        if (bookingCodes.size() != request.bookingCodes().size()) {
            throw DomainException.validation("bookingCodes must not contain duplicates");
        }
        return lifecyclePort.completeCheckedInBatch(
                bookingCodes,
                bookingType,
                request.staffActorId()
        );
    }

    private BookingActionDetail complete(Booking booking, long staffActorId) {
        BookingLifecyclePolicy.requireCanComplete(booking);
        OffsetDateTime now = OffsetDateTime.now(clock);
        WriteBookingLifecyclePort.TransitionedBooking transitioned = lifecyclePort
                .markCompleted(booking.code())
                .orElseThrow(() -> concurrentTransition(booking.code()));
        recordStaffEvent(
                transitioned.id(),
                BookingEventType.COMPLETED,
                staffActorId,
                "Booking service completed"
        );
        return actionDetail(transitioned, now, null);
    }

    @Override
    @Transactional
    public BookingActionDetail waitForCustomer(BookingActionCommand command) {
        AuthorizedBooking authorized = requireAuthorized(
                command.bookingCode(),
                command.keycloakUserId(),
                SecurityPermission.BOOKING_MANAGE
        );
        OffsetDateTime now = OffsetDateTime.now(clock);
        BookingNoShowPolicy.requireCanWaitForCustomer(authorized.booking(), now);
        OffsetDateTime deadline = BookingNoShowPolicy.deadline(authorized.booking());
        WriteBookingLifecyclePort.TransitionedBooking transitioned = lifecyclePort
                .markWaitingForCustomer(command.bookingCode(), deadline)
                .orElseThrow(() -> concurrentTransition(command.bookingCode()));
        recordStaffEvent(
                transitioned.id(),
                BookingEventType.HOLD_30M,
                authorized.staff().id(),
                "Customer contacted; slot held until " + deadline
        );
        return actionDetail(transitioned, now, deadline);
    }

    @Override
    @Transactional
    public BookingActionDetail markNoShow(BookingActionCommand command) {
        AuthorizedBooking authorized = requireAuthorized(
                command.bookingCode(),
                command.keycloakUserId(),
                SecurityPermission.BOOKING_MANAGE
        );
        return markNoShow(authorized.booking(), authorized.staff().id());
    }

    @Override
    @Transactional
    public BookingRef markNoShow(BookingOwnedActionRequest request) {
        Booking booking = requireOwnedBooking(request);
        return toRef(markNoShow(booking, request.staffActorId()), booking.id());
    }

    private BookingActionDetail markNoShow(Booking booking, long staffActorId) {
        OffsetDateTime now = OffsetDateTime.now(clock);
        BookingNoShowPolicy.requireCanMarkNoShow(booking, now);
        OffsetDateTime deadline = BookingNoShowPolicy.deadline(booking);
        WriteBookingLifecyclePort.TransitionedBooking transitioned = lifecyclePort
                .markNoShow(
                        booking.code(),
                        booking.status(),
                        now,
                        deadline
                )
                .orElseThrow(() -> concurrentTransition(booking.code()));
        lifecyclePort.releaseResourceSlots(transitioned.id(), now);
        recordStaffEvent(
                transitioned.id(),
                BookingEventType.NO_SHOW,
                staffActorId,
                "Customer did not arrive by " + deadline + "; no restoration is eligible"
        );
        recordNoShowOutbox(booking, now);
        return actionDetail(transitioned, now, deadline);
    }

    @Override
    @Transactional
    public BookingCancellationDetail cancelMemberRequested(CancelBookingCommand command) {
        return cancel(command, BookingCancellationOrigin.MEMBER, SecurityPermission.BOOKING_MANAGE);
    }

    @Override
    @Transactional
    public BookingCancellationDetail cancelByGym(CancelBookingCommand command) {
        return cancel(
                command,
                BookingCancellationOrigin.GYM,
                SecurityPermission.BOOKING_CANCEL_GYM
        );
    }

    @Override
    @Transactional
    public BookingCancellationRef cancel(BookingOwnedCancellationRequest request) {
        Booking booking = requireOwnedBooking(request);
        BookingCancellationOrigin origin = Enums.requireStrict(
                BookingCancellationOrigin.class,
                "cancellationOrigin",
                request.cancellationOrigin()
        );
        String reason = requireCancellationReason(request.reason());
        StaffRef actor = staffDirectory.findRefById(request.staffActorId())
                .orElseThrow(() -> DomainException.notFound(
                        "Staff actor not found: " + request.staffActorId()
                ));
        BookingCancellationDetail detail = cancel(
                booking,
                actor.id(),
                actor.employeeCode(),
                origin,
                reason
        );
        RestorationEligibility restoration = detail.restoration();
        return new BookingCancellationRef(
                booking.id(),
                detail.bookingCode(),
                detail.status().name(),
                restoration.restorationEligible(),
                restoration.refundEligible(),
                restoration.quotaRestorationEligible()
        );
    }

    private BookingCancellationDetail cancel(
            CancelBookingCommand command,
            BookingCancellationOrigin origin,
            SecurityPermission permission
    ) {
        AuthorizedBooking authorized = requireAuthorized(
                command.bookingCode(),
                command.keycloakUserId(),
                permission
        );
        return cancel(
                authorized.booking(),
                authorized.staff().id(),
                authorized.staff().employeeCode(),
                origin,
                command.reason()
        );
    }

    private BookingCancellationDetail cancel(
            Booking booking,
            long staffActorId,
            String staffActorCode,
            BookingCancellationOrigin origin,
            String reason
    ) {
        OffsetDateTime now = OffsetDateTime.now(clock);
        RestorationEligibility restoration = BookingCancellationPolicy.evaluate(
                booking,
                origin,
                now
        );
        WriteBookingLifecyclePort.TransitionedBooking transitioned = lifecyclePort
                .cancel(
                        booking.code(),
                        booking.status(),
                        origin,
                        reason
                )
                .orElseThrow(() -> concurrentTransition(booking.code()));
        lifecyclePort.releaseResourceSlots(transitioned.id(), now);
        lifecyclePort.releaseHeldHold(transitioned.id());
        recordStaffEvent(
                transitioned.id(),
                BookingEventType.CANCELLED,
                staffActorId,
                cancellationEventNote(origin, reason, restoration)
        );
        recordCancellationOutbox(booking, origin, reason, now, restoration);
        auditRecorder.record(AuditRecord.staffAction(
                staffActorId,
                staffActorCode,
                "BOOKING_CANCELLED",
                "BOOKING",
                booking.id(),
                booking.code(),
                booking.branchId(),
                new BookingCancellationSnapshot(
                        booking.status(),
                        null,
                        false,
                        false,
                        false,
                        false
                ),
                new BookingCancellationSnapshot(
                        transitioned.status(),
                        origin,
                        reason != null,
                        restoration.restorationEligible(),
                        restoration.refundEligible(),
                        restoration.quotaRestorationEligible()
                )
        ));
        return new BookingCancellationDetail(
                transitioned.code(),
                transitioned.status(),
                origin,
                reason,
                now,
                restoration
        );
    }

    private Booking requireOwnedBooking(BookingOwnedActionRequest request) {
        if (request == null) {
            throw DomainException.validation("booking action request is required");
        }
        return requireOwnedBooking(
                request.bookingCode(),
                request.expectedBookingType(),
                request.staffActorId()
        );
    }

    private Booking requireOwnedBooking(BookingOwnedCancellationRequest request) {
        if (request == null) {
            throw DomainException.validation("booking cancellation request is required");
        }
        return requireOwnedBooking(
                request.bookingCode(),
                request.expectedBookingType(),
                request.staffActorId()
        );
    }

    private Booking requireOwnedBooking(
            String bookingCode,
            String expectedBookingType,
            long staffActorId
    ) {
        String normalizedCode = Validations.requireText(bookingCode, "bookingCode");
        BookingType expectedType = Enums.requireStrict(
                BookingType.class,
                "expectedBookingType",
                expectedBookingType
        );
        if (staffActorId <= 0) {
            throw DomainException.validation("staffActorId must be > 0");
        }
        Booking booking = readBookingPort.findByCode(normalizedCode)
                .orElseThrow(() -> DomainException.notFound(
                        "Booking not found: " + normalizedCode
                ));
        if (booking.type() != expectedType) {
            throw DomainException.validation(
                    "Booking " + normalizedCode + " is not owned by " + expectedType
            );
        }
        return booking;
    }

    private AuthorizedBooking requireAuthorized(
            String bookingCode,
            String keycloakUserId,
            SecurityPermission permission
    ) {
        Booking booking = readBookingPort.findByCode(bookingCode)
                .orElseThrow(() -> DomainException.notFound(
                        "Booking not found: " + bookingCode
                ));
        BookingActionRoutingPolicy.requireGenericActionSupported(booking.type());
        BranchRef branch = branchDirectory.findRefById(booking.branchId())
                .orElseThrow(() -> DomainException.conflict(
                        "Booking branch no longer exists: " + booking.branchId()
                ));
        StaffPrincipalRef staff = authorizationService.requireBranchPermission(
                keycloakUserId,
                branch.code(),
                permission
        );
        return new AuthorizedBooking(booking, staff);
    }

    private void recordStaffEvent(
            long bookingId,
            BookingEventType eventType,
            long staffId,
            String note
    ) {
        writeBookingPort.insertEvent(new WriteBookingPort.NewBookingEvent(
                bookingId,
                eventType,
                BookingActorType.STAFF,
                staffId,
                note
        ));
    }

    private void recordCancellationOutbox(
            Booking booking,
            BookingCancellationOrigin origin,
            String reason,
            OffsetDateTime cancelledAt,
            RestorationEligibility restoration
    ) {
        Map<String, Object> payload = basePayload(booking);
        payload.put("cancelledBy", origin.name());
        payload.put("reason", reason);
        payload.put("cancelledAt", cancelledAt.toString());
        payload.put("restorationEligible", restoration.restorationEligible());
        payload.put("refundEligible", restoration.refundEligible());
        payload.put("quotaRestorationEligible", restoration.quotaRestorationEligible());
        if (booking.usedQuotaType() != null && booking.usedQuotaAmount() != null) {
            payload.put("usedQuotaType", booking.usedQuotaType().name());
            payload.put("usedQuotaAmount", booking.usedQuotaAmount());
        }
        outboxRecorder.record(
                "booking",
                booking.id(),
                "BookingCancellationRecorded",
                payload
        );
    }

    private void recordNoShowOutbox(Booking booking, OffsetDateTime noShowAt) {
        Map<String, Object> payload = basePayload(booking);
        payload.put("noShowAt", noShowAt.toString());
        payload.put("restorationEligible", false);
        payload.put("refundEligible", false);
        payload.put("quotaRestorationEligible", false);
        outboxRecorder.record("booking", booking.id(), "BookingNoShowRecorded", payload);
    }

    private static Map<String, Object> basePayload(Booking booking) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("eventVersion", 1);
        payload.put("bookingCode", booking.code());
        payload.put("bookingType", booking.type().name());
        payload.put("memberId", booking.memberId());
        payload.put("branchId", booking.branchId());
        payload.put("startTime", booking.period().startTime().toString());
        payload.put("endTime", booking.period().endTime().toString());
        return payload;
    }

    private static String cancellationEventNote(
            BookingCancellationOrigin origin,
            String reason,
            RestorationEligibility restoration
    ) {
        return "Cancelled by " + origin
                + "; restorationEligible=" + restoration.restorationEligible()
                + "; refundEligible=" + restoration.refundEligible()
                + "; quotaRestorationEligible=" + restoration.quotaRestorationEligible()
                + "; reason=" + reason;
    }

    private static BookingActionDetail actionDetail(
            WriteBookingLifecyclePort.TransitionedBooking transitioned,
            OffsetDateTime actionAt,
            OffsetDateTime deadline
    ) {
        return new BookingActionDetail(
                transitioned.code(),
                transitioned.status(),
                actionAt,
                deadline
        );
    }

    private static BookingRef toRef(BookingActionDetail detail, long bookingId) {
        return new BookingRef(bookingId, detail.bookingCode(), detail.status().name());
    }

    private static String requireCancellationReason(String reason) {
        String normalized = Validations.requireText(reason, "reason");
        if (normalized.length() > CANCELLATION_REASON_MAX_LENGTH) {
            throw DomainException.validation("reason must not exceed 2000 characters");
        }
        return normalized;
    }

    private static DomainException concurrentTransition(String bookingCode) {
        return DomainException.conflict(
                "Booking status changed concurrently or action is no longer valid: " + bookingCode
        );
    }

    private record AuthorizedBooking(Booking booking, StaffPrincipalRef staff) {
    }

    private record BookingCancellationSnapshot(
            BookingStatus status,
            BookingCancellationOrigin origin,
            boolean reasonProvided,
            boolean restorationEligible,
            boolean refundEligible,
            boolean quotaRestorationEligible
    ) {
    }
}
