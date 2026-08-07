package com.gym.booking.application.service;

import com.gym.booking.application.command.InterruptBookingCommand;
import com.gym.booking.application.command.ReassignBookingResourceCommand;
import com.gym.booking.application.port.in.ManageBookingInterruptionUseCase;
import com.gym.booking.application.port.out.ReadBookingPort;
import com.gym.booking.application.port.out.WriteBookingInterruptionPort;
import com.gym.booking.application.port.out.WriteBookingLifecyclePort;
import com.gym.booking.application.port.out.WriteBookingPort;
import com.gym.booking.application.view.BookingInterruptionDetail;
import com.gym.booking.application.view.BookingResourceReassignmentDetail;
import com.gym.booking.domain.Booking;
import com.gym.booking.domain.BookingActionRoutingPolicy;
import com.gym.booking.domain.BookingActorType;
import com.gym.booking.domain.BookingEventType;
import com.gym.booking.domain.BookingInterruptionDecision;
import com.gym.booking.domain.BookingInterruptionPolicy;
import com.gym.booking.domain.BookingInterruptionReason;
import com.gym.booking.domain.BookingPeriod;
import com.gym.booking.domain.BookingResource;
import com.gym.branch.api.BranchDirectory;
import com.gym.branch.api.BranchRef;
import com.gym.messaging.api.OutboxRecorder;
import com.gym.security.api.BranchAuthorizationService;
import com.gym.security.api.SecurityPermission;
import com.gym.shared.error.DomainException;
import com.gym.shared.persistence.SqlErrors;
import com.gym.staff.api.StaffPrincipalRef;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
class BookingInterruptionCommandService implements ManageBookingInterruptionUseCase {
    private static final String RESOURCE_OVERLAP_CONSTRAINT = "ex_resource_overlap";

    private final ReadBookingPort readBookingPort;
    private final WriteBookingInterruptionPort interruptionPort;
    private final WriteBookingLifecyclePort lifecyclePort;
    private final WriteBookingPort writeBookingPort;
    private final BranchDirectory branchDirectory;
    private final BranchAuthorizationService authorizationService;
    private final OutboxRecorder outboxRecorder;
    private final Clock clock;

    BookingInterruptionCommandService(
            ReadBookingPort readBookingPort,
            WriteBookingInterruptionPort interruptionPort,
            WriteBookingLifecyclePort lifecyclePort,
            WriteBookingPort writeBookingPort,
            BranchDirectory branchDirectory,
            BranchAuthorizationService authorizationService,
            OutboxRecorder outboxRecorder,
            Clock clock
    ) {
        this.readBookingPort = readBookingPort;
        this.interruptionPort = interruptionPort;
        this.lifecyclePort = lifecyclePort;
        this.writeBookingPort = writeBookingPort;
        this.branchDirectory = branchDirectory;
        this.authorizationService = authorizationService;
        this.outboxRecorder = outboxRecorder;
        this.clock = clock;
    }

    @Override
    @Transactional
    public BookingInterruptionDetail interrupt(InterruptBookingCommand command) {
        AuthorizedBooking authorized = requireAuthorized(
                command.bookingCode(),
                command.keycloakUserId()
        );
        OffsetDateTime occurredAt = OffsetDateTime.now(clock);
        BookingInterruptionDecision decision = BookingInterruptionPolicy.evaluateAbort(
                authorized.booking(),
                command.reason(),
                occurredAt
        );
        WriteBookingInterruptionPort.GuardedBooking aborted = interruptionPort.abort(
                        command.bookingCode(),
                        authorized.booking().status(),
                        occurredAt
                )
                .orElseThrow(() -> concurrentAction(command.bookingCode()));
        lifecyclePort.releaseResourceSlots(aborted.id(), occurredAt);

        WriteBookingInterruptionPort.InsertedInterruption inserted = insertInterruption(
                aborted.id(),
                command.reason(),
                decision,
                null,
                null,
                authorized.staff().id(),
                occurredAt
        );
        recordEvent(
                aborted.id(),
                BookingEventType.ABORTED,
                authorized.staff().id(),
                "Session aborted; interruption=" + inserted.code()
                        + "; reason=" + command.reason()
                        + "; resolution=" + decision.resolution()
                        + "; approvalStatus=" + decision.approvalStatus()
        );
        recordOutbox(
                "BookingInterrupted",
                authorized.booking(),
                inserted.code(),
                command.reason().name(),
                decision,
                occurredAt,
                null,
                null
        );

        return new BookingInterruptionDetail(
                inserted.code(),
                aborted.code(),
                aborted.status(),
                command.reason(),
                decision.resolution(),
                decision.approvalStatus(),
                decision.restoration(),
                occurredAt
        );
    }

    @Override
    @Transactional
    public BookingResourceReassignmentDetail reassignResource(
            ReassignBookingResourceCommand command
    ) {
        AuthorizedBooking authorized = requireAuthorized(
                command.bookingCode(),
                command.keycloakUserId()
        );
        OffsetDateTime occurredAt = OffsetDateTime.now(clock);
        BookingInterruptionDecision decision =
                BookingInterruptionPolicy.evaluateResourceReassignment(
                        authorized.booking(),
                        command.reason(),
                        occurredAt
                );
        BookingPeriod remainingPeriod = BookingInterruptionPolicy.remainingPeriod(
                authorized.booking(),
                occurredAt
        );

        try {
            WriteBookingInterruptionPort.GuardedBooking guarded = interruptionPort
                    .guardResourceReassignment(
                            command.bookingCode(),
                            authorized.booking().status(),
                            occurredAt
                    )
                    .orElseThrow(() -> concurrentAction(command.bookingCode()));
            int released = interruptionPort.releaseActiveResource(
                    guarded.id(),
                    command.currentResource(),
                    occurredAt
            );
            if (released != 1) {
                throw DomainException.conflict(
                        "Current booking resource is not active: "
                                + resourceLabel(command.currentResource())
                );
            }
            writeBookingPort.insertResourceSlots(
                    guarded.id(),
                    remainingPeriod,
                    List.of(command.replacementResource())
            );

            WriteBookingInterruptionPort.InsertedInterruption inserted = insertInterruption(
                    guarded.id(),
                    command.reason(),
                    decision,
                    command.currentResource(),
                    command.replacementResource(),
                    authorized.staff().id(),
                    occurredAt
            );
            recordEvent(
                    guarded.id(),
                    BookingEventType.RESOURCE_REASSIGNED,
                    authorized.staff().id(),
                    "Resource reassigned; interruption=" + inserted.code()
                            + "; from=" + resourceLabel(command.currentResource())
                            + "; to=" + resourceLabel(command.replacementResource())
            );
            recordOutbox(
                    "BookingResourceReassigned",
                    authorized.booking(),
                    inserted.code(),
                    command.reason().name(),
                    decision,
                    occurredAt,
                    command.currentResource(),
                    command.replacementResource()
            );

            return new BookingResourceReassignmentDetail(
                    inserted.code(),
                    guarded.code(),
                    guarded.status(),
                    command.reason(),
                    decision.resolution(),
                    decision.approvalStatus(),
                    decision.restoration(),
                    command.currentResource(),
                    command.replacementResource(),
                    remainingPeriod,
                    occurredAt
            );
        } catch (DataIntegrityViolationException exception) {
            if (SqlErrors.mentionsConstraint(exception, RESOURCE_OVERLAP_CONSTRAINT)) {
                throw DomainException.conflict(
                        "Replacement booking resource is already reserved for the remaining period"
                );
            }
            throw exception;
        }
    }

    private AuthorizedBooking requireAuthorized(String bookingCode, String keycloakUserId) {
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
                SecurityPermission.BOOKING_MANAGE
        );
        return new AuthorizedBooking(booking, staff);
    }

    private WriteBookingInterruptionPort.InsertedInterruption insertInterruption(
            long bookingId,
            BookingInterruptionReason reason,
            BookingInterruptionDecision decision,
            BookingResource previousResource,
            BookingResource replacementResource,
            long staffId,
            OffsetDateTime occurredAt
    ) {
        return interruptionPort.insert(new WriteBookingInterruptionPort.NewInterruption(
                bookingId,
                reason,
                decision.resolution(),
                decision.approvalStatus(),
                decision.restoration(),
                previousResource,
                replacementResource,
                staffId,
                occurredAt
        ));
    }

    private void recordEvent(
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

    private void recordOutbox(
            String eventType,
            Booking booking,
            String interruptionCode,
            String reason,
            BookingInterruptionDecision decision,
            OffsetDateTime occurredAt,
            BookingResource previousResource,
            BookingResource replacementResource
    ) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("eventVersion", 1);
        payload.put("bookingCode", booking.code());
        payload.put("interruptionCode", interruptionCode);
        payload.put("reason", reason);
        payload.put("resolution", decision.resolution().name());
        payload.put("approvalStatus", decision.approvalStatus().name());
        payload.put("restorationEligible", decision.restoration().restorationEligible());
        payload.put("refundEligible", decision.restoration().refundEligible());
        payload.put(
                "quotaRestorationEligible",
                decision.restoration().quotaRestorationEligible()
        );
        payload.put("occurredAt", occurredAt.toString());
        if (previousResource != null) {
            payload.put("previousResource", resourcePayload(previousResource));
        }
        if (replacementResource != null) {
            payload.put("replacementResource", resourcePayload(replacementResource));
        }
        outboxRecorder.record("booking", booking.id(), eventType, payload);
    }

    private static Map<String, Object> resourcePayload(BookingResource resource) {
        return Map.of(
                "resourceType", resource.type().name(),
                "resourceId", resource.id()
        );
    }

    private static String resourceLabel(BookingResource resource) {
        return resource.type() + ":" + resource.id();
    }

    private static DomainException concurrentAction(String bookingCode) {
        return DomainException.conflict(
                "Booking status changed concurrently or interruption is no longer valid: "
                        + bookingCode
        );
    }

    private record AuthorizedBooking(Booking booking, StaffPrincipalRef staff) {
    }
}
