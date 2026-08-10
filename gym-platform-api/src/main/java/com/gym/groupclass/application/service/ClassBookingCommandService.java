package com.gym.groupclass.application.service;

import com.gym.booking.api.BookingProvisioning;
import com.gym.booking.api.BookingRef;
import com.gym.booking.api.ConfirmedBookingRequest;
import com.gym.branch.api.BranchDirectory;
import com.gym.branch.api.BranchRef;
import com.gym.groupclass.application.command.BookClassSessionCommand;
import com.gym.groupclass.application.port.in.BookClassSessionUseCase;
import com.gym.groupclass.application.port.out.ReadGroupClassPort;
import com.gym.groupclass.application.port.out.WriteGroupClassPort;
import com.gym.groupclass.application.view.ClassBookingDetail;
import com.gym.groupclass.domain.ClassPass;
import com.gym.groupclass.domain.ClassPassEligibilityPolicy;
import com.gym.kyc.api.KycDirectory;
import com.gym.member.api.MemberDirectory;
import com.gym.member.api.MemberRef;
import com.gym.messaging.api.OutboxRecorder;
import com.gym.security.api.BranchAuthorizationService;
import com.gym.security.api.SecurityPermission;
import com.gym.shared.error.DomainException;
import com.gym.shared.persistence.SqlErrors;
import com.gym.staff.api.StaffPrincipalRef;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
class ClassBookingCommandService implements BookClassSessionUseCase {
    private static final String BOOKING_TYPE = "GROUP_CLASS";
    private static final String QUOTA_TYPE = "CLASS_SESSION";

    private final ReadGroupClassPort readPort;
    private final WriteGroupClassPort writePort;
    private final MemberDirectory memberDirectory;
    private final BranchDirectory branchDirectory;
    private final KycDirectory kycDirectory;
    private final BookingProvisioning bookingProvisioning;
    private final BranchAuthorizationService authorizationService;
    private final ClassBookingDetailAssembler assembler;
    private final OutboxRecorder outboxRecorder;
    private final Clock clock;

    ClassBookingCommandService(
            ReadGroupClassPort readPort,
            WriteGroupClassPort writePort,
            MemberDirectory memberDirectory,
            BranchDirectory branchDirectory,
            KycDirectory kycDirectory,
            BookingProvisioning bookingProvisioning,
            BranchAuthorizationService authorizationService,
            ClassBookingDetailAssembler assembler,
            OutboxRecorder outboxRecorder,
            Clock clock
    ) {
        this.readPort = readPort;
        this.writePort = writePort;
        this.memberDirectory = memberDirectory;
        this.branchDirectory = branchDirectory;
        this.kycDirectory = kycDirectory;
        this.bookingProvisioning = bookingProvisioning;
        this.authorizationService = authorizationService;
        this.assembler = assembler;
        this.outboxRecorder = outboxRecorder;
        this.clock = clock;
    }

    @Override
    @Transactional
    public ClassBookingDetail handle(BookClassSessionCommand command) {
        ReadGroupClassPort.ClassSessionSource session = requireSession(command.sessionCode());
        BranchRef branch = requireBranch(session);
        StaffPrincipalRef actor = authorizationService.requireBranchPermission(
                command.keycloakUserId(),
                branch.code(),
                SecurityPermission.BOOKING_MANAGE
        );
        MemberRef member = memberDirectory.findRefByCode(command.memberCode())
                .orElseThrow(() -> DomainException.validation(
                        "memberCode not found: " + command.memberCode()
                ));
        OffsetDateTime now = OffsetDateTime.now(clock);
        Long classPassId = consumeEntitlement(command, member, session, now);

        if (writePort.incrementSessionBookingCount(session.id()) == 0) {
            throw DomainException.conflict(
                    "Class session is full or no longer open for booking"
            );
        }
        BookingRef booking = bookingProvisioning.createConfirmedWithEntitlement(
                new ConfirmedBookingRequest(
                        BOOKING_TYPE,
                        member.id(),
                        branch.id(),
                        session.startTime(),
                        session.endTime(),
                        List.of(),
                        QUOTA_TYPE,
                        BigDecimal.ONE,
                        actor.id()
                )
        );

        WriteGroupClassPort.InsertedClassBooking inserted;
        try {
            inserted = writePort.insertClassBooking(new WriteGroupClassPort.NewClassBooking(
                    booking.id(),
                    session.id(),
                    member.id(),
                    classPassId
            ));
        } catch (DataIntegrityViolationException exception) {
            throw translateClassBookingConflict(exception);
        }
        recordCreated(inserted.id(), booking.code(), session.code(), member.code(), classPassId);
        return assembler.toDetail(reload(booking.id()));
    }

    private Long consumeEntitlement(
            BookClassSessionCommand command,
            MemberRef member,
            ReadGroupClassPort.ClassSessionSource session,
            OffsetDateTime now
    ) {
        if (command.usesTrialEntitlement()) {
            if (!kycDirectory.isTrialActive(member.id(), now)) {
                throw DomainException.validation(
                        "Member does not have an active trial entitlement"
                );
            }
            writePort.lockTrialEntitlement(member.id());
            if (readPort.existsUnrestoredTrialEntitlement(member.id())) {
                throw DomainException.conflict(
                        "Trial group-class entitlement has already been consumed"
                );
            }
            return null;
        }

        ClassPass pass = readPort.findPassByCode(command.classPassCode())
                .orElseThrow(() -> DomainException.validation(
                        "classPassCode not found: " + command.classPassCode()
                ));
        ClassPassEligibilityPolicy.requireConsumable(
                pass,
                member.id(),
                session.classTypeId(),
                now
        );
        if (writePort.consumeClassPass(
                pass.id(),
                member.id(),
                session.classTypeId(),
                now
        ) == 0) {
            throw DomainException.conflict(
                    "Class pass was concurrently consumed or is no longer valid"
            );
        }
        return pass.id();
    }

    private ReadGroupClassPort.ClassSessionSource requireSession(String sessionCode) {
        return readPort.findSessionByCode(sessionCode)
                .orElseThrow(() -> DomainException.notFound(
                        "Class session not found: " + sessionCode
                ));
    }

    private BranchRef requireBranch(ReadGroupClassPort.ClassSessionSource session) {
        return branchDirectory.findRefById(session.branchId())
                .orElseThrow(() -> DomainException.conflict(
                        "Class session branch no longer exists: " + session.code()
                ));
    }

    private ReadGroupClassPort.ClassBookingSource reload(long bookingId) {
        return readPort.findClassBookingByBookingId(bookingId)
                .orElseThrow(() -> DomainException.notFound(
                        "Created class booking could not be reloaded"
                ));
    }

    private void recordCreated(
            long classBookingId,
            String bookingCode,
            String sessionCode,
            String memberCode,
            Long classPassId
    ) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("eventVersion", 1);
        payload.put("bookingCode", bookingCode);
        payload.put("classSessionCode", sessionCode);
        payload.put("memberCode", memberCode);
        payload.put("entitlementType", classPassId == null ? "TRIAL" : "CLASS_PASS");
        payload.put("createdAt", OffsetDateTime.now(clock).toString());
        outboxRecorder.record(
                "class_booking",
                classBookingId,
                "ClassBookingCreated",
                payload
        );
    }

    private static DomainException translateClassBookingConflict(
            DataIntegrityViolationException exception
    ) {
        if (SqlErrors.mentionsConstraint(exception, "ux_class_booking_member_session")) {
            return DomainException.conflict("Member already booked this class session");
        }
        if (SqlErrors.mentionsConstraint(exception, "ux_class_trial_entitlement_active")) {
            return DomainException.conflict(
                    "Trial group-class entitlement has already been consumed"
            );
        }
        throw exception;
    }
}
