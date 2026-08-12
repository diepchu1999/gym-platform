package com.gym.massage.application.service;

import com.gym.audit.api.AuditRecord;
import com.gym.audit.api.AuditRecorder;
import com.gym.booking.api.BookingInterruptionRef;
import com.gym.booking.api.BookingOwnedInterruption;
import com.gym.booking.api.BookingOwnedInterruptionRequest;
import com.gym.massage.application.command.InterruptMassageBookingCommand;
import com.gym.massage.application.port.in.InterruptMassageBookingUseCase;
import com.gym.massage.application.port.out.WriteMassagePort;
import com.gym.massage.application.view.MassageBookingInterruptionDetail;
import com.gym.massage.domain.MassageRoomStatus;
import com.gym.messaging.api.OutboxRecorder;
import com.gym.security.api.SecurityPermission;
import com.gym.security.api.BranchAuthorizationService;
import com.gym.shared.error.DomainException;
import com.gym.staff.api.StaffPrincipalRef;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.Map;
import java.util.Set;

@Service
class MassageBookingInterruptionService implements InterruptMassageBookingUseCase {
    private static final String BOOKING_TYPE = "MASSAGE";
    private static final Set<String> REASONS = Set.of(
            "STAFF_NEGLIGENCE_SERIOUS_INJURY",
            "FACILITY_INCIDENT"
    );

    private final MassageOwnedBookingSupport support;
    private final WriteMassagePort writePort;
    private final BookingOwnedInterruption bookingInterruption;
    private final BranchAuthorizationService authorizationService;
    private final AuditRecorder auditRecorder;
    private final OutboxRecorder outboxRecorder;
    private final Clock clock;

    MassageBookingInterruptionService(
            MassageOwnedBookingSupport support,
            WriteMassagePort writePort,
            BookingOwnedInterruption bookingInterruption,
            BranchAuthorizationService authorizationService,
            AuditRecorder auditRecorder,
            OutboxRecorder outboxRecorder,
            Clock clock
    ) {
        this.support = support;
        this.writePort = writePort;
        this.bookingInterruption = bookingInterruption;
        this.authorizationService = authorizationService;
        this.auditRecorder = auditRecorder;
        this.outboxRecorder = outboxRecorder;
        this.clock = clock;
    }

    @Override
    @Transactional
    public MassageBookingInterruptionDetail handle(
            InterruptMassageBookingCommand command
    ) {
        if (!REASONS.contains(command.reason())) {
            throw DomainException.validation(
                    "Massage interruptions support reasons: "
                            + String.join(", ", REASONS)
            );
        }
        MassageOwnedBookingSupport.OwnedMassageBooking owned = support.requireOwned(
                command.bookingCode()
        );
        StaffPrincipalRef actor = authorizationService.requireBranchPermission(
                command.keycloakUserId(),
                owned.branch().code(),
                SecurityPermission.BOOKING_MANAGE
        );
        MassageRoomStatus roomStatus = writePort.lockRoom(owned.room().id())
                .orElseThrow(() -> DomainException.conflict(
                        "Massage room was concurrently removed: " + owned.room().code()
                ));
        if (roomStatus != MassageRoomStatus.AVAILABLE) {
            throw DomainException.conflict(
                    "Massage room must be AVAILABLE before recording an interruption (status="
                            + roomStatus + ")"
            );
        }
        BookingInterruptionRef interrupted = bookingInterruption.interrupt(
                new BookingOwnedInterruptionRequest(
                        owned.booking().code(),
                        BOOKING_TYPE,
                        command.reason(),
                        actor.id()
                )
        );
        if (writePort.updateRoomStatus(
                owned.room().id(),
                MassageRoomStatus.AVAILABLE,
                MassageRoomStatus.CLEANING
        ) != 1) {
            throw DomainException.conflict(
                    "Massage room status changed concurrently: " + owned.room().code()
            );
        }
        OffsetDateTime now = OffsetDateTime.now(clock);
        auditRecorder.record(AuditRecord.staffAction(
                actor,
                "MASSAGE_BOOKING_INTERRUPTED",
                "massage_booking",
                owned.ownedBooking().id(),
                interrupted.bookingCode(),
                owned.branch().id(),
                Map.of("status", owned.booking().status()),
                Map.of(
                        "status", interrupted.status(),
                        "interruptionCode", interrupted.interruptionCode(),
                        "reason", command.reason()
                )
        ));
        outboxRecorder.record(
                "massage_booking",
                owned.ownedBooking().id(),
                "MassageBookingInterrupted",
                Map.of(
                        "eventVersion", 1,
                        "bookingCode", interrupted.bookingCode(),
                        "interruptionCode", interrupted.interruptionCode(),
                        "reason", command.reason(),
                        "occurredAt", now.toString()
                )
        );
        return new MassageBookingInterruptionDetail(
                interrupted.interruptionCode(),
                interrupted.bookingCode(),
                interrupted.status(),
                interrupted.resolution(),
                interrupted.approvalStatus(),
                interrupted.refundEligible(),
                interrupted.quotaRestorationEligible()
        );
    }
}
