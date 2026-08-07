package com.gym.pt.application.service;

import com.gym.booking.api.BookingCancellationRef;
import com.gym.booking.api.BookingDirectory;
import com.gym.booking.api.BookingOwnedCancellationRequest;
import com.gym.booking.api.BookingOwnedLifecycle;
import com.gym.booking.api.BookingScheduleRef;
import com.gym.branch.api.BranchDirectory;
import com.gym.branch.api.BranchRef;
import com.gym.messaging.api.OutboxRecorder;
import com.gym.pt.application.command.CancelPtBookingCommand;
import com.gym.pt.application.port.in.CancelPtBookingUseCase;
import com.gym.pt.application.port.out.ReadPtPort;
import com.gym.pt.application.port.out.WritePtPort;
import com.gym.pt.application.view.PtBookingCancellationDetail;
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
class PtBookingCancellationService implements CancelPtBookingUseCase {
    private static final String BOOKING_TYPE = "PT";

    private final ReadPtPort readPort;
    private final WritePtPort writePort;
    private final BookingDirectory bookingDirectory;
    private final BookingOwnedLifecycle bookingLifecycle;
    private final BranchDirectory branchDirectory;
    private final BranchAuthorizationService authorizationService;
    private final OutboxRecorder outboxRecorder;
    private final Clock clock;

    PtBookingCancellationService(
            ReadPtPort readPort,
            WritePtPort writePort,
            BookingDirectory bookingDirectory,
            BookingOwnedLifecycle bookingLifecycle,
            BranchDirectory branchDirectory,
            BranchAuthorizationService authorizationService,
            OutboxRecorder outboxRecorder,
            Clock clock
    ) {
        this.readPort = readPort;
        this.writePort = writePort;
        this.bookingDirectory = bookingDirectory;
        this.bookingLifecycle = bookingLifecycle;
        this.branchDirectory = branchDirectory;
        this.authorizationService = authorizationService;
        this.outboxRecorder = outboxRecorder;
        this.clock = clock;
    }

    @Override
    @Transactional
    public PtBookingCancellationDetail handle(CancelPtBookingCommand command) {
        BookingScheduleRef booking = requireBooking(command.bookingCode());
        ReadPtPort.PtBookingSource ptBooking = requirePtBooking(booking.id());
        BranchRef branch = branchDirectory.findRefById(booking.branchId())
                .orElseThrow(() -> DomainException.conflict(
                        "PT booking branch no longer exists: " + booking.code()
                ));
        SecurityPermission permission = command.origin()
                == CancelPtBookingCommand.CancellationOrigin.GYM
                ? SecurityPermission.BOOKING_CANCEL_GYM
                : SecurityPermission.BOOKING_MANAGE;
        StaffPrincipalRef actor = authorizationService.requireBranchPermission(
                command.keycloakUserId(),
                branch.code(),
                permission
        );
        BookingCancellationRef cancelled = bookingLifecycle.cancel(
                new BookingOwnedCancellationRequest(
                        booking.code(),
                        BOOKING_TYPE,
                        command.origin().name(),
                        command.reason(),
                        actor.id()
                )
        );
        OffsetDateTime cancelledAt = OffsetDateTime.now(clock);
        boolean restored = restoreEntitlement(ptBooking, cancelled, cancelledAt);
        outboxRecorder.record(
                "pt_booking",
                ptBooking.id(),
                "PtBookingCancelled",
                Map.of(
                        "eventVersion", 1,
                        "bookingCode", booking.code(),
                        "cancelledBy", command.origin().name(),
                        "entitlementRestored", restored,
                        "cancelledAt", cancelledAt.toString()
                )
        );
        return new PtBookingCancellationDetail(
                cancelled.code(),
                cancelled.status(),
                restored
        );
    }

    private boolean restoreEntitlement(
            ReadPtPort.PtBookingSource ptBooking,
            BookingCancellationRef cancelled,
            OffsetDateTime restoredAt
    ) {
        if (!cancelled.quotaRestorationEligible()) {
            return false;
        }
        if (writePort.claimEntitlementRestoration(
                ptBooking.bookingId(),
                restoredAt
        ) == 0) {
            throw DomainException.conflict(
                    "PT booking entitlement was already restored: " + cancelled.code()
            );
        }
        if (writePort.restoreSessionPass(
                ptBooking.ptSessionPassId(),
                restoredAt
        ) == 0) {
            throw DomainException.conflict(
                    "PT session pass cannot be restored beyond its total sessions"
            );
        }
        return true;
    }

    private BookingScheduleRef requireBooking(String code) {
        BookingScheduleRef booking = bookingDirectory.findScheduleByCode(code)
                .orElseThrow(() -> DomainException.notFound(
                        "Booking not found: " + code
                ));
        if (!BOOKING_TYPE.equals(booking.type())) {
            throw DomainException.validation("Booking is not owned by the PT module");
        }
        return booking;
    }

    private ReadPtPort.PtBookingSource requirePtBooking(long bookingId) {
        return readPort.findPtBookingByBookingId(bookingId)
                .orElseThrow(() -> DomainException.validation(
                        "Booking is not owned by the PT module"
                ));
    }
}
