package com.gym.booking.application.service;

import com.gym.booking.api.BookingInterruptionRef;
import com.gym.booking.api.GroupBookingInterruption;
import com.gym.booking.api.GroupBookingInterruptionRequest;
import com.gym.booking.api.GroupBookingInterruptionResult;
import com.gym.booking.api.BookingOwnedInterruption;
import com.gym.booking.api.BookingOwnedInterruptionRequest;
import com.gym.booking.api.BookingOwnedResourceReassignmentRequest;
import com.gym.booking.api.BookingResourceReassignmentRef;
import com.gym.booking.api.BookingResourceRef;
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
import com.gym.booking.domain.BookingResourceType;
import com.gym.booking.domain.BookingType;
import com.gym.branch.api.BranchDirectory;
import com.gym.branch.api.BranchRef;
import com.gym.messaging.api.OutboxRecorder;
import com.gym.security.api.BranchAuthorizationService;
import com.gym.security.api.SecurityPermission;
import com.gym.shared.error.DomainException;
import com.gym.shared.persistence.SqlErrors;
import com.gym.shared.validation.Enums;
import com.gym.shared.validation.Validations;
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
class BookingInterruptionCommandService implements ManageBookingInterruptionUseCase,
        BookingOwnedInterruption, GroupBookingInterruption {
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
        return interrupt(
                authorized.booking(),
                command.reason(),
                authorized.staff().id(),
                null
        );
    }

    private BookingInterruptionDetail interrupt(
            Booking booking,
            BookingInterruptionReason reason,
            long staffActorId,
            String sourceGroupIncidentCode
    ) {
        OffsetDateTime occurredAt = OffsetDateTime.now(clock);
        BookingInterruptionDecision decision = BookingInterruptionPolicy.evaluateAbort(
                booking,
                reason,
                occurredAt
        );
        WriteBookingInterruptionPort.GuardedBooking aborted = interruptionPort.abort(
                        booking.code(),
                        booking.status(),
                        occurredAt
                )
                .orElseThrow(() -> concurrentAction(booking.code()));
        lifecyclePort.releaseResourceSlots(aborted.id(), occurredAt);

        WriteBookingInterruptionPort.InsertedInterruption inserted = insertInterruption(
                aborted.id(),
                reason,
                decision,
                null,
                null,
                staffActorId,
                occurredAt,
                sourceGroupIncidentCode
        );
        recordEvent(
                aborted.id(),
                BookingEventType.ABORTED,
                staffActorId,
                "Session aborted; interruption=" + inserted.code()
                        + "; reason=" + reason
                        + "; resolution=" + decision.resolution()
                        + "; approvalStatus=" + decision.approvalStatus()
        );
        recordOutbox(
                "BookingInterrupted",
                booking,
                inserted.code(),
                reason.name(),
                decision,
                occurredAt,
                null,
                null
        );

        return new BookingInterruptionDetail(
                inserted.code(),
                aborted.code(),
                aborted.status(),
                reason,
                decision.resolution(),
                decision.approvalStatus(),
                decision.restoration(),
                occurredAt
        );
    }

    @Override
    @Transactional
    public GroupBookingInterruptionResult interrupt(GroupBookingInterruptionRequest request) {
        if (request == null || request.bookingIds() == null || request.bookingIds().isEmpty()) {
            throw DomainException.validation("bookingIds are required");
        }
        BookingType expectedType = Enums.requireStrict(
                BookingType.class,
                "expectedBookingType",
                request.expectedBookingType()
        );
        String sourceCode = Validations.requireText(
                request.sourceGroupIncidentCode(),
                "sourceGroupIncidentCode"
        );
        BookingInterruptionReason reason = Enums.requireStrict(
                BookingInterruptionReason.class,
                "reason",
                request.reason()
        );
        if (request.staffActorId() <= 0) {
            throw DomainException.validation("staffActorId must be > 0");
        }
        List<Long> ids = request.bookingIds().stream().distinct().sorted().toList();
        List<Booking> bookings = readBookingPort.lockByIds(ids);
        if (bookings.size() != ids.size()) {
            throw DomainException.conflict(
                    "One or more group booking references no longer exist"
            );
        }
        OffsetDateTime occurredAt = OffsetDateTime.now(clock);
        List<WriteBookingInterruptionPort.NewGroupInterruption> candidates =
                new java.util.ArrayList<>();
        Map<Long, Booking> bookingsById = new HashMap<>();
        int ignored = 0;
        for (Booking booking : bookings) {
            if (booking.type() != expectedType) {
                throw DomainException.conflict(
                        "Group interruption contains a booking not owned by " + expectedType
                );
            }
            if (booking.status() != com.gym.booking.domain.BookingStatus.CHECKED_IN
                    && booking.status() != com.gym.booking.domain.BookingStatus.IN_PROGRESS) {
                ignored++;
                continue;
            }
            BookingInterruptionDecision decision = BookingInterruptionPolicy.evaluateAbort(
                    booking,
                    reason,
                    occurredAt
            );
            candidates.add(new WriteBookingInterruptionPort.NewGroupInterruption(
                    booking.id(),
                    booking.code(),
                    booking.status(),
                    reason,
                    decision
            ));
            bookingsById.put(booking.id(), booking);
        }
        List<WriteBookingInterruptionPort.GroupInterruptedBooking> interrupted =
                candidates.isEmpty()
                        ? List.of()
                        : interruptionPort.abortGroup(
                                candidates,
                                sourceCode,
                                request.staffActorId(),
                                occurredAt
                        );
        if (interrupted.size() != candidates.size()) {
            throw DomainException.conflict(
                    "One or more checked-in group bookings changed concurrently"
            );
        }
        Map<Long, WriteBookingInterruptionPort.NewGroupInterruption> candidatesById =
                candidates.stream().collect(java.util.stream.Collectors.toMap(
                        WriteBookingInterruptionPort.NewGroupInterruption::bookingId,
                        java.util.function.Function.identity()
                ));
        List<BookingInterruptionRef> results = interrupted.stream()
                .map(value -> {
                    WriteBookingInterruptionPort.NewGroupInterruption candidate =
                            candidatesById.get(value.bookingId());
                    Booking booking = bookingsById.get(value.bookingId());
                    recordOutbox(
                            "BookingInterrupted",
                            booking,
                            value.interruptionCode(),
                            candidate.reason().name(),
                            candidate.decision(),
                            occurredAt,
                            null,
                            null
                    );
                    return new BookingInterruptionRef(
                            value.interruptionCode(),
                            value.bookingId(),
                            value.bookingCode(),
                            value.status().name(),
                            candidate.decision().resolution().name(),
                            candidate.decision().approvalStatus().name(),
                            candidate.decision().restoration().restorationEligible(),
                            candidate.decision().restoration().refundEligible(),
                            candidate.decision().restoration().quotaRestorationEligible()
                    );
                })
                .toList();
        return new GroupBookingInterruptionResult(results, ignored);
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
        return reassignResource(
                authorized.booking(),
                command.reason(),
                command.currentResource(),
                command.replacementResource(),
                authorized.staff().id()
        );
    }

    private BookingResourceReassignmentDetail reassignResource(
            Booking booking,
            BookingInterruptionReason reason,
            BookingResource currentResource,
            BookingResource replacementResource,
            long staffActorId
    ) {
        OffsetDateTime occurredAt = OffsetDateTime.now(clock);
        BookingInterruptionDecision decision =
                BookingInterruptionPolicy.evaluateResourceReassignment(
                        booking,
                        reason,
                        occurredAt
                );
        BookingPeriod remainingPeriod = BookingInterruptionPolicy.remainingPeriod(
                booking,
                occurredAt
        );

        try {
            WriteBookingInterruptionPort.GuardedBooking guarded = interruptionPort
                    .guardResourceReassignment(
                            booking.code(),
                            booking.status(),
                            occurredAt
                    )
                    .orElseThrow(() -> concurrentAction(booking.code()));
            int released = interruptionPort.releaseActiveResource(
                    guarded.id(),
                    currentResource,
                    occurredAt
            );
            if (released != 1) {
                throw DomainException.conflict(
                        "Current booking resource is not active: "
                                + resourceLabel(currentResource)
                );
            }
            writeBookingPort.insertResourceSlots(
                    guarded.id(),
                    remainingPeriod,
                    List.of(replacementResource)
            );

            WriteBookingInterruptionPort.InsertedInterruption inserted = insertInterruption(
                    guarded.id(),
                    reason,
                    decision,
                    currentResource,
                    replacementResource,
                    staffActorId,
                    occurredAt,
                    null
            );
            recordEvent(
                    guarded.id(),
                    BookingEventType.RESOURCE_REASSIGNED,
                    staffActorId,
                    "Resource reassigned; interruption=" + inserted.code()
                            + "; from=" + resourceLabel(currentResource)
                            + "; to=" + resourceLabel(replacementResource)
            );
            recordOutbox(
                    "BookingResourceReassigned",
                    booking,
                    inserted.code(),
                    reason.name(),
                    decision,
                    occurredAt,
                    currentResource,
                    replacementResource
            );

            return new BookingResourceReassignmentDetail(
                    inserted.code(),
                    guarded.code(),
                    guarded.status(),
                    reason,
                    decision.resolution(),
                    decision.approvalStatus(),
                    decision.restoration(),
                    currentResource,
                    replacementResource,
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

    @Override
    @Transactional
    public BookingInterruptionRef interrupt(BookingOwnedInterruptionRequest request) {
        if (request == null) {
            throw DomainException.validation("booking interruption request is required");
        }
        Booking booking = requireOwnedBooking(
                request.bookingCode(),
                request.expectedBookingType(),
                request.staffActorId()
        );
        BookingInterruptionReason reason = Enums.requireStrict(
                BookingInterruptionReason.class,
                "reason",
                request.reason()
        );
        BookingInterruptionDetail detail = interrupt(
                booking,
                reason,
                request.staffActorId(),
                null
        );
        return new BookingInterruptionRef(
                detail.interruptionCode(),
                booking.id(),
                detail.bookingCode(),
                detail.status().name(),
                detail.resolution().name(),
                detail.approvalStatus().name(),
                detail.restoration().restorationEligible(),
                detail.restoration().refundEligible(),
                detail.restoration().quotaRestorationEligible()
        );
    }

    @Override
    @Transactional
    public BookingResourceReassignmentRef reassignResource(
            BookingOwnedResourceReassignmentRequest request
    ) {
        if (request == null) {
            throw DomainException.validation("booking resource reassignment request is required");
        }
        Booking booking = requireOwnedBooking(
                request.bookingCode(),
                request.expectedBookingType(),
                request.staffActorId()
        );
        BookingInterruptionReason reason = Enums.requireStrict(
                BookingInterruptionReason.class,
                "reason",
                request.reason()
        );
        BookingResource previous = toDomain(request.currentResource(), "currentResource");
        BookingResource replacement = toDomain(
                request.replacementResource(),
                "replacementResource"
        );
        if (previous.equals(replacement)) {
            throw DomainException.validation("replacementResource must differ from currentResource");
        }
        BookingResourceReassignmentDetail detail = reassignResource(
                booking,
                reason,
                previous,
                replacement,
                request.staffActorId()
        );
        return new BookingResourceReassignmentRef(
                detail.interruptionCode(),
                booking.id(),
                detail.bookingCode(),
                detail.status().name(),
                toApi(detail.previousResource()),
                toApi(detail.replacementResource())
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

    private static BookingResource toDomain(BookingResourceRef resource, String field) {
        if (resource == null) {
            throw DomainException.validation(field + " is required");
        }
        return BookingResource.of(
                Enums.requireStrict(
                        BookingResourceType.class,
                        field + ".resourceType",
                        resource.resourceType()
                ),
                resource.resourceId()
        );
    }

    private static BookingResourceRef toApi(BookingResource resource) {
        return new BookingResourceRef(resource.type().name(), resource.id());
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
            OffsetDateTime occurredAt,
            String sourceGroupIncidentCode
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
                occurredAt,
                sourceGroupIncidentCode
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
