package com.gym.groupclass.application.service;

import com.gym.booking.api.BookingCancellationRef;
import com.gym.booking.api.BookingDirectory;
import com.gym.booking.api.BookingOwnedCancellationRequest;
import com.gym.booking.api.BookingOwnedLifecycle;
import com.gym.booking.api.BookingRef;
import com.gym.branch.api.BranchDirectory;
import com.gym.branch.api.BranchRef;
import com.gym.groupclass.application.command.CancelClassBookingCommand;
import com.gym.groupclass.application.port.in.CancelClassBookingUseCase;
import com.gym.groupclass.application.port.out.ReadGroupClassPort;
import com.gym.groupclass.application.port.out.WriteGroupClassPort;
import com.gym.groupclass.application.view.ClassBookingCancellationDetail;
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
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.Set;

@Service
class ClassBookingCancellationService implements CancelClassBookingUseCase {
    private static final String BOOKING_TYPE = "GROUP_CLASS";

    private final ReadGroupClassPort readPort;
    private final WriteGroupClassPort writePort;
    private final BookingDirectory bookingDirectory;
    private final BookingOwnedLifecycle bookingLifecycle;
    private final BranchDirectory branchDirectory;
    private final BranchAuthorizationService authorizationService;
    private final OutboxRecorder outboxRecorder;
    private final Clock clock;

    ClassBookingCancellationService(
            ReadGroupClassPort readPort,
            WriteGroupClassPort writePort,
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
    public ClassBookingCancellationDetail handle(CancelClassBookingCommand command) {
        BookingRef booking = requireBooking(command.bookingCode());
        ReadGroupClassPort.ClassBookingSource classBooking = requireClassBooking(booking.id());
        ReadGroupClassPort.ClassSessionSource session = requireSession(
                classBooking.sessionCode()
        );
        BranchRef branch = requireBranch(session);
        SecurityPermission permission = command.origin()
                == CancelClassBookingCommand.CancellationOrigin.GYM
                ? SecurityPermission.BOOKING_CANCEL_GYM
                : SecurityPermission.BOOKING_MANAGE;
        StaffPrincipalRef actor = authorizationService.requireBranchPermission(
                command.keycloakUserId(),
                branch.code(),
                permission
        );
        return cancelOwned(
                booking,
                classBooking,
                session,
                command.origin(),
                command.reason(),
                actor
        );
    }

    void cancelSessionBookings(
            ReadGroupClassPort.ClassSessionSource session,
            StaffPrincipalRef actor
    ) {
        List<ReadGroupClassPort.ClassBookingSource> classBookings =
                readPort.listClassBookingsBySessionId(session.id());
        if (classBookings.isEmpty()) {
            return;
        }
        Map<Long, BookingRef> bookings = bookingDirectory.findRefsByIds(
                        classBookings.stream()
                                .map(ReadGroupClassPort.ClassBookingSource::bookingId)
                                .toList()
                )
                .stream()
                .collect(Collectors.toMap(BookingRef::id, Function.identity()));

        for (ReadGroupClassPort.ClassBookingSource classBooking : classBookings) {
            BookingRef booking = bookings.get(classBooking.bookingId());
            if (booking == null) {
                throw DomainException.conflict(
                        "Class session " + session.code() + " references a missing booking"
                );
            }
            if (isAlreadyCancelled(booking.status())) {
                continue;
            }
            cancelOwned(
                    booking,
                    classBooking,
                    session,
                    CancelClassBookingCommand.CancellationOrigin.GYM,
                    "Class session cancelled by gym",
                    actor
            );
        }
    }

    int cancelUnarrivedAfterIncident(
            ReadGroupClassPort.ClassSessionSource session,
            StaffPrincipalRef actor,
            Set<Long> interruptedBookingIds
    ) {
        List<ReadGroupClassPort.ClassBookingSource> classBookings =
                readPort.listClassBookingsBySessionId(session.id());
        Map<Long, BookingRef> bookings = bookingDirectory.findRefsByIds(
                        classBookings.stream()
                                .map(ReadGroupClassPort.ClassBookingSource::bookingId)
                                .toList()
                )
                .stream()
                .collect(Collectors.toMap(BookingRef::id, Function.identity()));
        int cancelled = 0;
        for (ReadGroupClassPort.ClassBookingSource classBooking : classBookings) {
            if (interruptedBookingIds.contains(classBooking.bookingId())) {
                continue;
            }
            BookingRef booking = bookings.get(classBooking.bookingId());
            if (booking == null) {
                throw DomainException.conflict(
                        "Class incident references a missing booking"
                );
            }
            if (isTerminalAfterSessionStart(booking.status())) {
                continue;
            }
            cancelOwned(
                    booking,
                    classBooking,
                    session,
                    CancelClassBookingCommand.CancellationOrigin.GYM,
                    "Class session aborted before member check-in",
                    actor
            );
            cancelled++;
        }
        return cancelled;
    }

    private ClassBookingCancellationDetail cancelOwned(
            BookingRef booking,
            ReadGroupClassPort.ClassBookingSource classBooking,
            ReadGroupClassPort.ClassSessionSource session,
            CancelClassBookingCommand.CancellationOrigin origin,
            String reason,
            StaffPrincipalRef actor
    ) {
        BookingCancellationRef cancelled = bookingLifecycle.cancel(
                new BookingOwnedCancellationRequest(
                        booking.code(),
                        BOOKING_TYPE,
                        origin.name(),
                        reason,
                        actor.id()
                )
        );
        OffsetDateTime restoredAt = OffsetDateTime.now(clock);
        boolean entitlementRestored = restoreEntitlement(
                classBooking,
                cancelled,
                restoredAt
        );
        if (writePort.decrementSessionBookingCount(session.id()) == 0) {
            throw DomainException.conflict(
                    "Class session booking count is already zero: " + session.code()
            );
        }
        recordCancelled(
                classBooking.id(),
                booking.code(),
                session.code(),
                origin,
                entitlementRestored,
                restoredAt
        );
        return new ClassBookingCancellationDetail(
                cancelled.code(),
                cancelled.status(),
                entitlementRestored
        );
    }

    private boolean restoreEntitlement(
            ReadGroupClassPort.ClassBookingSource classBooking,
            BookingCancellationRef cancelled,
            OffsetDateTime restoredAt
    ) {
        if (!cancelled.quotaRestorationEligible()) {
            return false;
        }
        if (writePort.claimEntitlementRestoration(
                classBooking.bookingId(),
                restoredAt
        ) == 0) {
            throw DomainException.conflict(
                    "Class booking entitlement was already restored: " + cancelled.code()
            );
        }
        if (classBooking.classPassId() != null
                && writePort.restoreClassPass(classBooking.classPassId(), restoredAt) == 0) {
            throw DomainException.conflict(
                    "Class pass cannot be restored beyond its total sessions"
            );
        }
        return true;
    }

    private BookingRef requireBooking(String bookingCode) {
        return bookingDirectory.findRefByCode(bookingCode)
                .orElseThrow(() -> DomainException.notFound(
                        "Booking not found: " + bookingCode
                ));
    }

    private ReadGroupClassPort.ClassBookingSource requireClassBooking(long bookingId) {
        return readPort.findClassBookingByBookingId(bookingId)
                .orElseThrow(() -> DomainException.validation(
                        "Booking is not owned by the group-class module"
                ));
    }

    private ReadGroupClassPort.ClassSessionSource requireSession(String sessionCode) {
        return readPort.findSessionByCode(sessionCode)
                .orElseThrow(() -> DomainException.conflict(
                        "Class session no longer exists: " + sessionCode
                ));
    }

    private BranchRef requireBranch(ReadGroupClassPort.ClassSessionSource session) {
        return branchDirectory.findRefById(session.branchId())
                .orElseThrow(() -> DomainException.conflict(
                        "Class session branch no longer exists: " + session.code()
                ));
    }

    private void recordCancelled(
            long classBookingId,
            String bookingCode,
            String sessionCode,
            CancelClassBookingCommand.CancellationOrigin origin,
            boolean entitlementRestored,
            OffsetDateTime cancelledAt
    ) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("eventVersion", 1);
        payload.put("bookingCode", bookingCode);
        payload.put("classSessionCode", sessionCode);
        payload.put("cancelledBy", origin.name());
        payload.put("entitlementRestored", entitlementRestored);
        payload.put("cancelledAt", cancelledAt.toString());
        outboxRecorder.record(
                "class_booking",
                classBookingId,
                "ClassBookingCancelled",
                payload
        );
    }

    private static boolean isAlreadyCancelled(String status) {
        return "CANCELLED".equals(status) || "REFUNDED".equals(status);
    }

    private static boolean isTerminalAfterSessionStart(String status) {
        return switch (status) {
            case "CANCELLED", "REFUNDED", "NO_SHOW", "COMPLETED", "ABORTED", "EXPIRED" -> true;
            default -> false;
        };
    }
}
