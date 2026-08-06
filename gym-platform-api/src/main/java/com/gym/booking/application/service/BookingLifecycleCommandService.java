package com.gym.booking.application.service;

import com.gym.booking.application.command.BookingActionCommand;
import com.gym.booking.application.command.CancelBookingCommand;
import com.gym.booking.application.port.in.ManageBookingLifecycleUseCase;
import com.gym.booking.application.port.out.ReadBookingPort;
import com.gym.booking.application.port.out.WriteBookingLifecyclePort;
import com.gym.booking.application.port.out.WriteBookingPort;
import com.gym.booking.application.view.BookingActionDetail;
import com.gym.booking.application.view.BookingCancellationDetail;
import com.gym.booking.domain.Booking;
import com.gym.booking.domain.BookingActorType;
import com.gym.booking.domain.BookingCancellationOrigin;
import com.gym.booking.domain.BookingCancellationPolicy;
import com.gym.booking.domain.BookingEventType;
import com.gym.booking.domain.BookingLifecyclePolicy;
import com.gym.booking.domain.BookingNoShowPolicy;
import com.gym.booking.domain.BookingStatus;
import com.gym.booking.domain.RestorationEligibility;
import com.gym.branch.api.BranchDirectory;
import com.gym.branch.api.BranchRef;
import com.gym.messaging.api.OutboxRecorder;
import com.gym.security.api.BranchAuthorizationService;
import com.gym.security.api.SecurityPermission;
import com.gym.shared.error.DomainException;
import com.gym.staff.api.StaffPrincipalRef;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.Map;

@Service
class BookingLifecycleCommandService implements ManageBookingLifecycleUseCase {
    private final ReadBookingPort readBookingPort;
    private final WriteBookingLifecyclePort lifecyclePort;
    private final WriteBookingPort writeBookingPort;
    private final BranchDirectory branchDirectory;
    private final BranchAuthorizationService authorizationService;
    private final OutboxRecorder outboxRecorder;
    private final Clock clock;

    BookingLifecycleCommandService(
            ReadBookingPort readBookingPort,
            WriteBookingLifecyclePort lifecyclePort,
            WriteBookingPort writeBookingPort,
            BranchDirectory branchDirectory,
            BranchAuthorizationService authorizationService,
            OutboxRecorder outboxRecorder,
            Clock clock
    ) {
        this.readBookingPort = readBookingPort;
        this.lifecyclePort = lifecyclePort;
        this.writeBookingPort = writeBookingPort;
        this.branchDirectory = branchDirectory;
        this.authorizationService = authorizationService;
        this.outboxRecorder = outboxRecorder;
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
        OffsetDateTime now = OffsetDateTime.now(clock);
        BookingLifecyclePolicy.requireCanCheckIn(authorized.booking(), now);
        WriteBookingLifecyclePort.TransitionedBooking transitioned = lifecyclePort
                .markCheckedIn(command.bookingCode(), authorized.booking().status())
                .orElseThrow(() -> concurrentTransition(command.bookingCode()));
        recordStaffEvent(
                transitioned.id(),
                BookingEventType.CHECKED_IN,
                authorized.staff().id(),
                "Member checked in for booking"
        );
        return actionDetail(transitioned, now, authorized.booking().customerConfirmationDeadline());
    }

    @Override
    @Transactional
    public BookingActionDetail start(BookingActionCommand command) {
        AuthorizedBooking authorized = requireAuthorized(
                command.bookingCode(),
                command.keycloakUserId(),
                SecurityPermission.BOOKING_MANAGE
        );
        BookingLifecyclePolicy.requireCanStart(authorized.booking());
        OffsetDateTime now = OffsetDateTime.now(clock);
        WriteBookingLifecyclePort.TransitionedBooking transitioned = lifecyclePort
                .markInProgress(command.bookingCode())
                .orElseThrow(() -> concurrentTransition(command.bookingCode()));
        recordStaffEvent(
                transitioned.id(),
                BookingEventType.STARTED,
                authorized.staff().id(),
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
        BookingLifecyclePolicy.requireCanComplete(authorized.booking());
        OffsetDateTime now = OffsetDateTime.now(clock);
        WriteBookingLifecyclePort.TransitionedBooking transitioned = lifecyclePort
                .markCompleted(command.bookingCode())
                .orElseThrow(() -> concurrentTransition(command.bookingCode()));
        recordStaffEvent(
                transitioned.id(),
                BookingEventType.COMPLETED,
                authorized.staff().id(),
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
        OffsetDateTime now = OffsetDateTime.now(clock);
        BookingNoShowPolicy.requireCanMarkNoShow(authorized.booking(), now);
        OffsetDateTime deadline = BookingNoShowPolicy.deadline(authorized.booking());
        WriteBookingLifecyclePort.TransitionedBooking transitioned = lifecyclePort
                .markNoShow(
                        command.bookingCode(),
                        authorized.booking().status(),
                        now,
                        deadline
                )
                .orElseThrow(() -> concurrentTransition(command.bookingCode()));
        lifecyclePort.releaseResourceSlots(transitioned.id(), now);
        recordStaffEvent(
                transitioned.id(),
                BookingEventType.NO_SHOW,
                authorized.staff().id(),
                "Customer did not arrive by " + deadline + "; no restoration is eligible"
        );
        recordNoShowOutbox(authorized.booking(), now);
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
        OffsetDateTime now = OffsetDateTime.now(clock);
        RestorationEligibility restoration = BookingCancellationPolicy.evaluate(
                authorized.booking(),
                origin,
                now
        );
        WriteBookingLifecyclePort.TransitionedBooking transitioned = lifecyclePort
                .cancel(
                        command.bookingCode(),
                        authorized.booking().status(),
                        origin,
                        command.reason()
                )
                .orElseThrow(() -> concurrentTransition(command.bookingCode()));
        lifecyclePort.releaseResourceSlots(transitioned.id(), now);
        lifecyclePort.releaseHeldHold(transitioned.id());
        recordStaffEvent(
                transitioned.id(),
                BookingEventType.CANCELLED,
                authorized.staff().id(),
                cancellationEventNote(origin, command.reason(), restoration)
        );
        recordCancellationOutbox(authorized.booking(), origin, command.reason(), now, restoration);
        // TODO(P8 audit): record staff cancellation as a sensitive audit action.
        return new BookingCancellationDetail(
                transitioned.code(),
                transitioned.status(),
                origin,
                command.reason(),
                now,
                restoration
        );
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

    private static DomainException concurrentTransition(String bookingCode) {
        return DomainException.conflict(
                "Booking status changed concurrently or action is no longer valid: " + bookingCode
        );
    }

    private record AuthorizedBooking(Booking booking, StaffPrincipalRef staff) {
    }
}
