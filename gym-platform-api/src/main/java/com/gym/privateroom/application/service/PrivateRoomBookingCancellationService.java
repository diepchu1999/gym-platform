package com.gym.privateroom.application.service;

import com.gym.booking.api.BookingCancellationRef;
import com.gym.booking.api.BookingOwnedCancellationRequest;
import com.gym.booking.api.BookingOwnedLifecycle;
import com.gym.messaging.api.OutboxRecorder;
import com.gym.privateroom.application.command.CancelPrivateRoomBookingCommand;
import com.gym.privateroom.application.port.in.CancelPrivateRoomBookingUseCase;
import com.gym.privateroom.application.port.out.ReadPrivateRoomPort;
import com.gym.privateroom.application.port.out.WritePrivateRoomPort;
import com.gym.privateroom.application.view.PrivateRoomBookingCancellationDetail;
import com.gym.privateroom.domain.QuotaReservationStatus;
import com.gym.security.api.SecurityPermission;
import com.gym.shared.error.DomainException;
import com.gym.staff.api.StaffPrincipalRef;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.Map;

@Service
class PrivateRoomBookingCancellationService implements CancelPrivateRoomBookingUseCase {
    private static final String BOOKING_TYPE = "PRIVATE_ROOM";

    private final PrivateRoomOwnedBookingSupport support;
    private final ReadPrivateRoomPort readPort;
    private final WritePrivateRoomPort writePort;
    private final BookingOwnedLifecycle bookingLifecycle;
    private final OutboxRecorder outboxRecorder;
    private final Clock clock;

    PrivateRoomBookingCancellationService(
            PrivateRoomOwnedBookingSupport support,
            ReadPrivateRoomPort readPort,
            WritePrivateRoomPort writePort,
            BookingOwnedLifecycle bookingLifecycle,
            OutboxRecorder outboxRecorder,
            Clock clock
    ) {
        this.support = support;
        this.readPort = readPort;
        this.writePort = writePort;
        this.bookingLifecycle = bookingLifecycle;
        this.outboxRecorder = outboxRecorder;
        this.clock = clock;
    }

    @Override
    @Transactional
    public PrivateRoomBookingCancellationDetail handle(
            CancelPrivateRoomBookingCommand command
    ) {
        PrivateRoomOwnedBookingSupport.OwnedPrivateRoomBooking owned = support.requireOwned(
                command.bookingCode()
        );
        SecurityPermission permission = command.origin()
                == CancelPrivateRoomBookingCommand.CancellationOrigin.GYM
                ? SecurityPermission.BOOKING_CANCEL_GYM
                : SecurityPermission.BOOKING_MANAGE;
        StaffPrincipalRef actor = support.authorize(
                owned,
                command.keycloakUserId(),
                permission
        );
        BookingCancellationRef cancelled = bookingLifecycle.cancel(
                new BookingOwnedCancellationRequest(
                        owned.booking().code(),
                        BOOKING_TYPE,
                        command.origin().name(),
                        command.reason(),
                        actor.id()
                )
        );
        OffsetDateTime cancelledAt = OffsetDateTime.now(clock);
        boolean quotaMoved = "PENDING_PAYMENT".equals(owned.booking().status())
                ? releasePendingReservation(owned, cancelledAt)
                : restoreConsumedQuota(owned, cancelled, cancelledAt);
        outboxRecorder.record(
                "private_room_booking",
                owned.ownedBooking().id(),
                "PrivateRoomBookingCancelled",
                Map.of(
                        "eventVersion", 1,
                        "bookingCode", cancelled.code(),
                        "cancelledBy", command.origin().name(),
                        "quotaReleasedOrRestored", quotaMoved,
                        "refundEligible", cancelled.refundEligible(),
                        "cancelledAt", cancelledAt.toString()
                )
        );
        return new PrivateRoomBookingCancellationDetail(
                cancelled.code(),
                cancelled.status(),
                quotaMoved,
                cancelled.refundEligible()
        );
    }

    private boolean releasePendingReservation(
            PrivateRoomOwnedBookingSupport.OwnedPrivateRoomBooking owned,
            OffsetDateTime releasedAt
    ) {
        if (owned.ownedBooking().quotaMinutes() == 0) {
            return false;
        }
        WritePrivateRoomPort.QuotaMoveResult result = writePort.releaseHeldReservation(
                owned.booking().id(),
                releasedAt
        );
        if (!result.consistent()) {
            throw DomainException.conflict(
                    "Private-room quota reservation counter is inconsistent with its ledger"
            );
        }
        if (result.moved()) {
            return true;
        }
        QuotaReservationStatus status = readPort.findReservationByBookingId(
                        owned.booking().id()
                )
                .map(ReadPrivateRoomPort.QuotaReservationSource::status)
                .orElseThrow(() -> DomainException.conflict(
                        "Private-room quota reservation is missing"
                ));
        if (status == QuotaReservationStatus.RELEASED) {
            return true;
        }
        throw DomainException.conflict(
                "Private-room quota reservation cannot be released from status " + status
        );
    }

    private boolean restoreConsumedQuota(
            PrivateRoomOwnedBookingSupport.OwnedPrivateRoomBooking owned,
            BookingCancellationRef cancelled,
            OffsetDateTime restoredAt
    ) {
        if (!cancelled.quotaRestorationEligible()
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
}
