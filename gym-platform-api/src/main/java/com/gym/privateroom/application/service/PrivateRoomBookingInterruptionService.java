package com.gym.privateroom.application.service;

import com.gym.booking.api.BookingInterruptionRef;
import com.gym.booking.api.BookingOwnedInterruption;
import com.gym.booking.api.BookingOwnedInterruptionRequest;
import com.gym.messaging.api.OutboxRecorder;
import com.gym.privateroom.application.command.InterruptPrivateRoomBookingCommand;
import com.gym.privateroom.application.port.in.InterruptPrivateRoomBookingUseCase;
import com.gym.privateroom.application.port.out.WritePrivateRoomPort;
import com.gym.privateroom.application.view.PrivateRoomBookingInterruptionDetail;
import com.gym.privateroom.domain.PrivateRoomStatus;
import com.gym.security.api.SecurityPermission;
import com.gym.shared.error.DomainException;
import com.gym.staff.api.StaffPrincipalRef;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.Map;
import java.util.List;

@Service
class PrivateRoomBookingInterruptionService implements InterruptPrivateRoomBookingUseCase {
    private static final String BOOKING_TYPE = "PRIVATE_ROOM";
    private static final List<String> SUPPORTED_REASONS = List.of(
            "STAFF_NEGLIGENCE_SERIOUS_INJURY",
            "FACILITY_INCIDENT",
            "CUSTOMER_REQUEST",
            "OTHER"
    );

    private final PrivateRoomOwnedBookingSupport support;
    private final WritePrivateRoomPort writePort;
    private final BookingOwnedInterruption bookingInterruption;
    private final OutboxRecorder outboxRecorder;
    private final Clock clock;

    PrivateRoomBookingInterruptionService(
            PrivateRoomOwnedBookingSupport support,
            WritePrivateRoomPort writePort,
            BookingOwnedInterruption bookingInterruption,
            OutboxRecorder outboxRecorder,
            Clock clock
    ) {
        this.support = support;
        this.writePort = writePort;
        this.bookingInterruption = bookingInterruption;
        this.outboxRecorder = outboxRecorder;
        this.clock = clock;
    }

    @Override
    @Transactional
    public PrivateRoomBookingInterruptionDetail handle(
            InterruptPrivateRoomBookingCommand command
    ) {
        requireSupportedReason(command.reason());
        PrivateRoomOwnedBookingSupport.OwnedPrivateRoomBooking owned = support.requireOwned(
                command.bookingCode()
        );
        StaffPrincipalRef actor = support.authorize(
                owned,
                command.keycloakUserId(),
                SecurityPermission.BOOKING_MANAGE
        );
        PrivateRoomStatus roomStatus = writePort.lockRoom(owned.room().id())
                .orElseThrow(() -> DomainException.conflict(
                        "Private room was concurrently removed: " + owned.room().code()
                ));
        if (roomStatus != PrivateRoomStatus.IN_USE) {
            throw DomainException.conflict(
                    "Private room must be IN_USE before recording an interruption (status="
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
        if (!"ABORTED".equals(interrupted.status())) {
            throw DomainException.conflict(
                    "Private-room interruption must end the booking as ABORTED"
            );
        }
        if (writePort.updateStatus(
                owned.room().id(),
                PrivateRoomStatus.IN_USE,
                PrivateRoomStatus.CLEANING
        ) == 0) {
            throw DomainException.conflict(
                    "Private room status changed concurrently: " + owned.room().code()
            );
        }

        OffsetDateTime interruptedAt = OffsetDateTime.now(clock);
        boolean quotaRestored = restoreQuota(owned, interrupted, interruptedAt);
        outboxRecorder.record(
                "private_room_booking",
                owned.ownedBooking().id(),
                "PrivateRoomBookingInterrupted",
                Map.of(
                        "eventVersion", 1,
                        "bookingCode", interrupted.bookingCode(),
                        "interruptionCode", interrupted.interruptionCode(),
                        "reason", command.reason(),
                        "resolution", interrupted.resolution(),
                        "quotaRestored", quotaRestored,
                        "refundEligible", interrupted.refundEligible(),
                        "interruptedAt", interruptedAt.toString()
                )
        );
        return new PrivateRoomBookingInterruptionDetail(
                interrupted.interruptionCode(),
                interrupted.bookingCode(),
                interrupted.status(),
                interrupted.resolution(),
                interrupted.approvalStatus(),
                quotaRestored,
                interrupted.refundEligible()
        );
    }

    private boolean restoreQuota(
            PrivateRoomOwnedBookingSupport.OwnedPrivateRoomBooking owned,
            BookingInterruptionRef interrupted,
            OffsetDateTime restoredAt
    ) {
        if (!interrupted.quotaRestorationEligible()
                || owned.ownedBooking().quotaMinutes() == 0) {
            return false;
        }
        WritePrivateRoomPort.QuotaMoveResult result = writePort.restoreUsedQuota(
                owned.booking().id(),
                restoredAt
        );
        if (!result.consistent()) {
            throw DomainException.conflict(
                    "Private-room used quota is inconsistent with its booking ledger"
            );
        }
        if (!result.moved()) {
            throw DomainException.conflict(
                    "Private-room quota was already restored: " + owned.booking().code()
            );
        }
        return true;
    }

    private static void requireSupportedReason(String reason) {
        if (!SUPPORTED_REASONS.contains(reason)) {
            throw DomainException.validation(
                    "Private-room interruptions support reasons: "
                            + String.join(", ", SUPPORTED_REASONS)
            );
        }
    }
}
