package com.gym.massage.application.service;

import com.gym.booking.api.BookingCancellationRef;
import com.gym.booking.api.BookingOwnedCancellationRequest;
import com.gym.booking.api.BookingOwnedLifecycle;
import com.gym.massage.application.command.CancelMassageBookingCommand;
import com.gym.massage.application.port.in.CancelMassageBookingUseCase;
import com.gym.massage.application.port.out.WriteMassagePort;
import com.gym.massage.application.view.MassageBookingCancellationDetail;
import com.gym.messaging.api.OutboxRecorder;
import com.gym.security.api.BranchAuthorizationService;
import com.gym.security.api.SecurityPermission;
import com.gym.shared.error.DomainException;
import com.gym.staff.api.StaffPrincipalRef;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.Map;

@Service
class MassageBookingCancellationService implements CancelMassageBookingUseCase {
    private static final String BOOKING_TYPE = "MASSAGE";

    private final MassageOwnedBookingSupport support;
    private final WriteMassagePort writePort;
    private final BookingOwnedLifecycle bookingLifecycle;
    private final BranchAuthorizationService authorizationService;
    private final OutboxRecorder outboxRecorder;
    private final Clock clock;

    MassageBookingCancellationService(
            MassageOwnedBookingSupport support,
            WriteMassagePort writePort,
            BookingOwnedLifecycle bookingLifecycle,
            BranchAuthorizationService authorizationService,
            OutboxRecorder outboxRecorder,
            Clock clock
    ) {
        this.support = support;
        this.writePort = writePort;
        this.bookingLifecycle = bookingLifecycle;
        this.authorizationService = authorizationService;
        this.outboxRecorder = outboxRecorder;
        this.clock = clock;
    }

    @Override
    @Transactional
    public MassageBookingCancellationDetail handle(CancelMassageBookingCommand command) {
        MassageOwnedBookingSupport.OwnedMassageBooking owned = support.requireOwned(
                command.bookingCode()
        );
        SecurityPermission permission = command.origin()
                == CancelMassageBookingCommand.CancellationOrigin.GYM
                ? SecurityPermission.BOOKING_CANCEL_GYM
                : SecurityPermission.BOOKING_MANAGE;
        StaffPrincipalRef actor = authorizationService.requireBranchPermission(
                command.keycloakUserId(),
                owned.branch().code(),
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
        boolean restored = restoreFreeQuotaIfEligible(owned, cancelled, cancelledAt);
        outboxRecorder.record(
                "massage_booking",
                owned.ownedBooking().id(),
                "MassageBookingCancelled",
                Map.of(
                        "eventVersion", 1,
                        "bookingCode", cancelled.code(),
                        "cancelledBy", command.origin().name(),
                        "freeQuotaRestored", restored,
                        "refundEligible", cancelled.refundEligible(),
                        "cancelledAt", cancelledAt.toString()
                )
        );
        return new MassageBookingCancellationDetail(
                cancelled.code(),
                cancelled.status(),
                restored,
                cancelled.refundEligible()
        );
    }

    private boolean restoreFreeQuotaIfEligible(
            MassageOwnedBookingSupport.OwnedMassageBooking owned,
            BookingCancellationRef cancelled,
            OffsetDateTime restoredAt
    ) {
        if (!owned.ownedBooking().freeQuotaUsed()
                || !cancelled.quotaRestorationEligible()) {
            return false;
        }
        WriteMassagePort.QuotaRestoreResult result = writePort.restoreFreeQuota(
                owned.booking().id(),
                restoredAt
        );
        if (!result.consistent()) {
            throw DomainException.conflict(
                    "Massage free quota is inconsistent with its booking ledger"
            );
        }
        if (!result.restored()) {
            throw DomainException.conflict(
                    "Massage free quota was already restored: " + owned.booking().code()
            );
        }
        return true;
    }
}
