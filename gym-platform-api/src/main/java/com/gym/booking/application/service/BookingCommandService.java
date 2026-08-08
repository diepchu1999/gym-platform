package com.gym.booking.application.service;

import com.gym.booking.api.BookingProvisioning;
import com.gym.booking.api.BookingRef;
import com.gym.booking.api.BookingResourceRef;
import com.gym.booking.api.ConfirmedBookingRequest;
import com.gym.booking.api.PendingBookingRef;
import com.gym.booking.api.PendingPaymentBookingRequest;
import com.gym.booking.application.command.CreateBookingCommand;
import com.gym.booking.application.port.in.BookingLifecycleAutomationUseCase;
import com.gym.booking.application.port.in.CreateBookingUseCase;
import com.gym.booking.application.port.out.WriteBookingPort;
import com.gym.booking.application.view.CreatedBookingDetail;
import com.gym.booking.domain.BookingActorType;
import com.gym.booking.domain.BookingActionRoutingPolicy;
import com.gym.booking.domain.BookingEventType;
import com.gym.booking.domain.BookingHoldPolicy;
import com.gym.booking.domain.BookingPaymentStatus;
import com.gym.booking.domain.BookingPeriod;
import com.gym.booking.domain.BookingQuotaType;
import com.gym.booking.domain.BookingResource;
import com.gym.booking.domain.BookingResourceType;
import com.gym.booking.domain.BookingStatus;
import com.gym.booking.domain.BookingType;
import com.gym.branch.api.BranchDirectory;
import com.gym.branch.api.BranchRef;
import com.gym.member.api.MemberDirectory;
import com.gym.member.api.MemberRef;
import com.gym.messaging.api.OutboxRecorder;
import com.gym.security.api.BranchAuthorizationService;
import com.gym.security.api.SecurityPermission;
import com.gym.shared.error.DomainException;
import com.gym.shared.persistence.SqlErrors;
import com.gym.shared.validation.Enums;
import com.gym.staff.api.StaffPrincipalRef;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
class BookingCommandService implements CreateBookingUseCase, BookingProvisioning {
    private static final String MEMBER_OVERLAP_CONSTRAINT = "ex_member_overlap";
    private static final String RESOURCE_OVERLAP_CONSTRAINT = "ex_resource_overlap";

    private final WriteBookingPort writeBookingPort;
    private final BookingLifecycleAutomationUseCase automation;
    private final MemberDirectory memberDirectory;
    private final BranchDirectory branchDirectory;
    private final BranchAuthorizationService authorizationService;
    private final OutboxRecorder outboxRecorder;
    private final Clock clock;
    private final Duration paymentHoldDuration;
    private final Duration minimumLeadTime;

    BookingCommandService(
            WriteBookingPort writeBookingPort,
            BookingLifecycleAutomationUseCase automation,
            MemberDirectory memberDirectory,
            BranchDirectory branchDirectory,
            BranchAuthorizationService authorizationService,
            OutboxRecorder outboxRecorder,
            Clock clock,
            @Value("${booking.payment-hold-duration}") Duration paymentHoldDuration,
            @Value("${booking.minimum-lead-time}") Duration minimumLeadTime
    ) {
        this.writeBookingPort = writeBookingPort;
        this.automation = automation;
        this.memberDirectory = memberDirectory;
        this.branchDirectory = branchDirectory;
        this.authorizationService = authorizationService;
        this.outboxRecorder = outboxRecorder;
        this.clock = clock;
        this.paymentHoldDuration = paymentHoldDuration;
        this.minimumLeadTime = minimumLeadTime;
    }

    @Override
    @Transactional
    public CreatedBookingDetail handle(CreateBookingCommand command) {
        BookingActionRoutingPolicy.requireGenericActionSupported(command.bookingType());
        BranchRef branch = branchDirectory.findRefByCode(command.branchCode())
                .orElseThrow(() -> DomainException.validation(
                        "branchCode not found: " + command.branchCode()
                ));
        StaffPrincipalRef staff = authorizationService.requireBranchPermission(
                command.keycloakUserId(),
                branch.code(),
                SecurityPermission.BOOKING_MANAGE
        );
        requireActiveBranch(branch);

        MemberRef member = memberDirectory.findRefByCode(command.memberCode())
                .orElseThrow(() -> DomainException.validation(
                        "memberCode not found: " + command.memberCode()
                ));
        OffsetDateTime now = OffsetDateTime.now(clock);
        OffsetDateTime holdExpiresAt = BookingHoldPolicy.calculateExpiry(
                now,
                command.period().startTime(),
                paymentHoldDuration,
                minimumLeadTime
        );
        automation.expireOverlappingHolds(command.period(), command.resources(), now);

        WriteBookingPort.InsertedBooking inserted = createBooking(
                new WriteBookingPort.NewBooking(
                        command.bookingType(),
                        member.id(),
                        branch.id(),
                        command.period(),
                        BookingStatus.PENDING_PAYMENT,
                        BookingPaymentStatus.PENDING_PAYMENT,
                        null,
                        null
                ),
                command.resources(),
                holdExpiresAt,
                new EventActor(BookingActorType.STAFF, staff.id()),
                "Paid booking reservation created through the admin API"
        );

        return new CreatedBookingDetail(
                inserted.code(),
                command.bookingType(),
                member.code(),
                branch.code(),
                command.period().startTime(),
                command.period().endTime(),
                BookingStatus.PENDING_PAYMENT,
                BookingPaymentStatus.PENDING_PAYMENT,
                command.resources(),
                holdExpiresAt,
                inserted.createdAt()
        );
    }

    @Override
    @Transactional
    public BookingRef createConfirmedWithEntitlement(ConfirmedBookingRequest request) {
        if (request == null) {
            throw DomainException.validation("confirmed booking request is required");
        }
        BookingType bookingType = Enums.requireStrict(
                BookingType.class,
                "bookingType",
                request.bookingType()
        );
        BookingPeriod period = BookingPeriod.of(request.startTime(), request.endTime());
        OffsetDateTime now = OffsetDateTime.now(clock);
        BookingHoldPolicy.requireMinimumLeadTime(
                now,
                period.startTime(),
                minimumLeadTime
        );
        List<BookingResource> resources = normalizeProvisionedResources(
                bookingType,
                request.resources()
        );
        BookingQuotaType quotaType = Enums.requireStrict(
                BookingQuotaType.class,
                "usedQuotaType",
                request.usedQuotaType()
        );
        BigDecimal quotaAmount = requirePositiveQuota(request.usedQuotaAmount());
        if (request.staffActorId() <= 0) {
            throw DomainException.validation("staffActorId must be > 0");
        }

        MemberRef member = memberDirectory.findRefById(request.memberId())
                .orElseThrow(() -> DomainException.validation(
                        "memberId not found: " + request.memberId()
                ));
        BranchRef branch = branchDirectory.findRefById(request.branchId())
                .orElseThrow(() -> DomainException.validation(
                        "branchId not found: " + request.branchId()
                ));
        requireActiveBranch(branch);
        automation.expireOverlappingHolds(period, resources, now);

        WriteBookingPort.InsertedBooking inserted = createBooking(
                new WriteBookingPort.NewBooking(
                        bookingType,
                        member.id(),
                        branch.id(),
                        period,
                        BookingStatus.CONFIRMED,
                        null,
                        quotaType,
                        quotaAmount
                ),
                resources,
                null,
                new EventActor(BookingActorType.STAFF, request.staffActorId()),
                "Booking confirmed after entitlement was consumed by the owning module"
        );
        return new BookingRef(inserted.id(), inserted.code(), BookingStatus.CONFIRMED.name());
    }

    @Override
    @Transactional
    public PendingBookingRef createPendingPayment(PendingPaymentBookingRequest request) {
        if (request == null) {
            throw DomainException.validation("pending payment booking request is required");
        }
        BookingType bookingType = Enums.requireStrict(
                BookingType.class,
                "bookingType",
                request.bookingType()
        );
        BookingPeriod period = BookingPeriod.of(request.startTime(), request.endTime());
        OffsetDateTime now = OffsetDateTime.now(clock);
        OffsetDateTime holdExpiresAt = BookingHoldPolicy.calculateExpiry(
                now,
                period.startTime(),
                paymentHoldDuration,
                minimumLeadTime
        );
        List<BookingResource> resources = normalizeProvisionedResources(
                bookingType,
                request.resources()
        );
        QuotaAllocation quota = normalizeOptionalQuota(
                request.reservedQuotaType(),
                request.reservedQuotaAmount()
        );
        if (request.staffActorId() <= 0) {
            throw DomainException.validation("staffActorId must be > 0");
        }
        MemberRef member = memberDirectory.findRefById(request.memberId())
                .orElseThrow(() -> DomainException.validation(
                        "memberId not found: " + request.memberId()
                ));
        BranchRef branch = branchDirectory.findRefById(request.branchId())
                .orElseThrow(() -> DomainException.validation(
                        "branchId not found: " + request.branchId()
                ));
        requireActiveBranch(branch);
        automation.expireOverlappingHolds(period, resources, now);

        WriteBookingPort.InsertedBooking inserted = createBooking(
                new WriteBookingPort.NewBooking(
                        bookingType,
                        member.id(),
                        branch.id(),
                        period,
                        BookingStatus.PENDING_PAYMENT,
                        BookingPaymentStatus.PENDING_PAYMENT,
                        quota.type(),
                        quota.amount()
                ),
                resources,
                holdExpiresAt,
                new EventActor(BookingActorType.STAFF, request.staffActorId()),
                "Paid booking reservation created by the owning vertical"
        );
        return new PendingBookingRef(
                inserted.id(),
                inserted.code(),
                BookingStatus.PENDING_PAYMENT.name(),
                holdExpiresAt
        );
    }

    @Override
    @Transactional
    public BookingRef confirmAfterPayment(long bookingId) {
        if (bookingId <= 0) {
            throw DomainException.validation("bookingId must be > 0");
        }
        try {
            OffsetDateTime confirmedAt = OffsetDateTime.now(clock);
            if (writeBookingPort.consumeActiveHold(bookingId, confirmedAt) == 0) {
                throw DomainException.conflict(
                        "Booking payment hold is missing, consumed, or expired"
                );
            }
            WriteBookingPort.ConfirmedBooking confirmed = writeBookingPort
                    .confirmAfterPayment(bookingId)
                    .orElseThrow(() -> DomainException.conflict(
                            "Booking is not awaiting a valid payment confirmation"
                    ));
            writeBookingPort.insertEvent(new WriteBookingPort.NewBookingEvent(
                    confirmed.id(),
                    BookingEventType.CONFIRMED,
                    BookingActorType.SYSTEM,
                    null,
                    "Booking confirmed after valid payment"
            ));
            outboxRecorder.record(
                    "booking",
                    confirmed.id(),
                    "BookingConfirmed",
                    Map.of(
                            "eventVersion", 1,
                            "bookingCode", confirmed.code(),
                            "confirmedAt", confirmedAt.toString()
                    )
            );
            return new BookingRef(confirmed.id(), confirmed.code(), confirmed.status().name());
        } catch (DataIntegrityViolationException exception) {
            throw translateOverlap(exception);
        }
    }

    private WriteBookingPort.InsertedBooking createBooking(
            WriteBookingPort.NewBooking booking,
            List<BookingResource> resources,
            OffsetDateTime holdExpiresAt,
            EventActor actor,
            String eventNote
    ) {
        try {
            WriteBookingPort.InsertedBooking inserted = writeBookingPort.insert(booking);
            writeBookingPort.insertResourceSlots(inserted.id(), booking.period(), resources);
            if (holdExpiresAt != null) {
                writeBookingPort.insertHold(new WriteBookingPort.NewBookingHold(
                        inserted.id(),
                        holdExpiresAt
                ));
            }
            writeBookingPort.insertEvent(new WriteBookingPort.NewBookingEvent(
                    inserted.id(),
                    BookingEventType.CREATED,
                    actor.type(),
                    actor.id(),
                    eventNote
            ));
            if (holdExpiresAt != null) {
                writeBookingPort.insertEvent(new WriteBookingPort.NewBookingEvent(
                        inserted.id(),
                        BookingEventType.HOLD_CREATED,
                        actor.type(),
                        actor.id(),
                        "Payment hold expires at " + holdExpiresAt
                ));
            }
            recordCreatedOutbox(inserted, booking, resources, holdExpiresAt);
            return inserted;
        } catch (DataIntegrityViolationException exception) {
            throw translateOverlap(exception);
        }
    }

    private static List<BookingResource> normalizeProvisionedResources(
            BookingType bookingType,
            List<BookingResourceRef> resources
    ) {
        if (bookingType == BookingType.GROUP_CLASS) {
            if (resources != null && !resources.isEmpty()) {
                throw DomainException.validation(
                        "GROUP_CLASS resources are owned by the group-class module"
                );
            }
            return List.of();
        }
        if (resources == null || resources.isEmpty()) {
            throw DomainException.validation("resources must contain at least one resource");
        }
        List<BookingResource> normalized = resources.stream()
                .map(BookingCommandService::normalizeProvisionedResource)
                .toList();
        Set<BookingResource> distinct = new HashSet<>(normalized);
        if (distinct.size() != normalized.size()) {
            throw DomainException.validation("resources must not contain duplicates");
        }
        return List.copyOf(normalized);
    }

    private static BookingResource normalizeProvisionedResource(BookingResourceRef resource) {
        if (resource == null) {
            throw DomainException.validation("resources must not contain null entries");
        }
        return BookingResource.of(
                Enums.requireStrict(
                        BookingResourceType.class,
                        "resourceType",
                        resource.resourceType()
                ),
                resource.resourceId()
        );
    }

    private static BigDecimal requirePositiveQuota(BigDecimal amount) {
        if (amount == null || amount.signum() <= 0) {
            throw DomainException.validation("usedQuotaAmount must be > 0");
        }
        return amount;
    }

    private static QuotaAllocation normalizeOptionalQuota(
            String quotaType,
            BigDecimal quotaAmount
    ) {
        if (quotaType == null && quotaAmount == null) {
            return new QuotaAllocation(null, null);
        }
        if (quotaType == null || quotaAmount == null) {
            throw DomainException.validation(
                    "reservedQuotaType and reservedQuotaAmount must be provided together"
            );
        }
        return new QuotaAllocation(
                Enums.requireStrict(BookingQuotaType.class, "reservedQuotaType", quotaType),
                requirePositiveQuota(quotaAmount)
        );
    }

    private static void requireActiveBranch(BranchRef branch) {
        if (!branch.active()) {
            throw DomainException.validation("Branch is inactive: " + branch.code());
        }
    }

    private static DomainException translateOverlap(DataIntegrityViolationException exception) {
        if (SqlErrors.mentionsConstraint(exception, MEMBER_OVERLAP_CONSTRAINT)) {
            return DomainException.conflict("Member already has an overlapping booking");
        }
        if (SqlErrors.mentionsConstraint(exception, RESOURCE_OVERLAP_CONSTRAINT)) {
            if (SqlErrors.mentionsText(exception, "MASSAGE_ROOM")) {
                return DomainException.conflict(
                        "Massage room is already reserved for this period"
                );
            }
            if (SqlErrors.mentionsText(exception, "MASSAGE_STAFF")) {
                return DomainException.conflict(
                        "Massage staff is already reserved for this period"
                );
            }
            return DomainException.conflict("Booking resource is already reserved for this period");
        }
        throw exception;
    }

    private void recordCreatedOutbox(
            WriteBookingPort.InsertedBooking inserted,
            WriteBookingPort.NewBooking booking,
            List<BookingResource> resources,
            OffsetDateTime holdExpiresAt
    ) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("eventVersion", 1);
        payload.put("bookingCode", inserted.code());
        payload.put("bookingType", booking.type().name());
        payload.put("status", booking.status().name());
        payload.put("memberId", booking.memberId());
        payload.put("branchId", booking.branchId());
        payload.put("startTime", booking.period().startTime().toString());
        payload.put("endTime", booking.period().endTime().toString());
        payload.put("createdAt", inserted.createdAt().toString());
        payload.put(
                "resources",
                resources.stream()
                        .map(resource -> Map.of(
                                "resourceType", resource.type().name(),
                                "resourceId", resource.id()
                        ))
                        .toList()
        );
        if (booking.paymentStatus() != null) {
            payload.put("paymentStatus", booking.paymentStatus().name());
        }
        if (booking.usedQuotaType() != null && booking.usedQuotaAmount() != null) {
            payload.put("usedQuotaType", booking.usedQuotaType().name());
            payload.put("usedQuotaAmount", booking.usedQuotaAmount());
        }
        if (holdExpiresAt != null) {
            payload.put("holdExpiresAt", holdExpiresAt.toString());
        }
        outboxRecorder.record("booking", inserted.id(), "BookingCreated", payload);
    }

    private record EventActor(BookingActorType type, Long id) {
    }

    private record QuotaAllocation(BookingQuotaType type, BigDecimal amount) {
    }
}
