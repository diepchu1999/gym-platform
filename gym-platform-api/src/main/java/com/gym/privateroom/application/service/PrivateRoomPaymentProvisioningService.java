package com.gym.privateroom.application.service;

import com.gym.booking.api.BookingDirectory;
import com.gym.booking.api.BookingProvisioning;
import com.gym.booking.api.BookingRef;
import com.gym.messaging.api.OutboxRecorder;
import com.gym.privateroom.api.PrivateRoomPaidBookingRef;
import com.gym.privateroom.api.PrivateRoomPaymentProvisioning;
import com.gym.privateroom.application.port.out.ReadPrivateRoomPort;
import com.gym.privateroom.application.port.out.WritePrivateRoomPort;
import com.gym.privateroom.domain.QuotaReservationStatus;
import com.gym.shared.error.DomainException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

@Service
class PrivateRoomPaymentProvisioningService implements PrivateRoomPaymentProvisioning {
    private static final String PENDING_PAYMENT = "PENDING_PAYMENT";
    private static final String CONFIRMED = "CONFIRMED";

    private final ReadPrivateRoomPort readPort;
    private final WritePrivateRoomPort writePort;
    private final BookingDirectory bookingDirectory;
    private final BookingProvisioning bookingProvisioning;
    private final OutboxRecorder outboxRecorder;
    private final Clock clock;

    PrivateRoomPaymentProvisioningService(
            ReadPrivateRoomPort readPort,
            WritePrivateRoomPort writePort,
            BookingDirectory bookingDirectory,
            BookingProvisioning bookingProvisioning,
            OutboxRecorder outboxRecorder,
            Clock clock
    ) {
        this.readPort = readPort;
        this.writePort = writePort;
        this.bookingDirectory = bookingDirectory;
        this.bookingProvisioning = bookingProvisioning;
        this.outboxRecorder = outboxRecorder;
        this.clock = clock;
    }

    @Override
    @Transactional
    public void claimPaymentOrder(long bookingId, long orderId) {
        if (bookingId <= 0 || orderId <= 0) {
            throw DomainException.validation("bookingId and orderId must be > 0");
        }
        if (writePort.claimPaymentOrder(bookingId, orderId) == 0) {
            throw DomainException.conflict(
                    "Private-room booking already has a payment order or is not payable"
            );
        }
    }

    @Override
    @Transactional
    public PrivateRoomPaidBookingRef activatePaidBooking(
            long bookingId,
            long orderId,
            BigDecimal paidAmount,
            String currency
    ) {
        if (bookingId <= 0 || orderId <= 0) {
            throw DomainException.validation("bookingId and orderId must be > 0");
        }
        if (paidAmount == null || paidAmount.signum() < 0) {
            throw DomainException.validation("paidAmount must be >= 0");
        }
        String normalizedCurrency = normalizeCurrency(currency);
        ReadPrivateRoomPort.PrivateRoomBookingSource owned = readPort
                .findBookingByBookingId(bookingId)
                .orElseThrow(() -> DomainException.validation(
                        "Booking is not owned by the private-room module"
                ));
        if (owned.paymentOrderId() == null || owned.paymentOrderId() != orderId) {
            throw DomainException.conflict(
                    "Payment order does not own this private-room booking"
            );
        }
        requireMatchingCharge(owned, paidAmount, normalizedCurrency);
        BookingRef booking = requireBooking(bookingId);
        if (CONFIRMED.equals(booking.status())) {
            requireAlreadyActivatedState(owned);
            return toRef(booking);
        }
        if (!PENDING_PAYMENT.equals(booking.status())) {
            throw DomainException.conflict(
                    "Private-room booking is not awaiting payment (status="
                            + booking.status() + ")"
            );
        }

        OffsetDateTime activatedAt = OffsetDateTime.now(clock);
        if (owned.quotaMinutes() > 0) {
            WritePrivateRoomPort.QuotaMoveResult result = writePort.consumeHeldReservation(
                    bookingId,
                    activatedAt
            );
            if (!result.consistent()) {
                throw DomainException.conflict(
                        "Private-room quota reservation counter is inconsistent with its ledger"
                );
            }
            if (!result.moved()) {
                throw DomainException.conflict(
                        "Private-room quota reservation is missing, released, or expired"
                );
            }
        }
        BookingRef confirmed = bookingProvisioning.confirmAfterPayment(bookingId);
        outboxRecorder.record(
                "private_room_booking",
                owned.id(),
                "PrivateRoomBookingPaid",
                Map.of(
                        "eventVersion", 1,
                        "bookingCode", confirmed.code(),
                        "paidAmount", paidAmount,
                        "currency", normalizedCurrency,
                        "activatedAt", activatedAt.toString()
                )
        );
        return toRef(confirmed);
    }

    private void requireAlreadyActivatedState(
            ReadPrivateRoomPort.PrivateRoomBookingSource owned
    ) {
        if (owned.quotaMinutes() == 0) {
            return;
        }
        QuotaReservationStatus status = readPort.findReservationByBookingId(
                        owned.bookingId()
                )
                .map(ReadPrivateRoomPort.QuotaReservationSource::status)
                .orElseThrow(() -> DomainException.conflict(
                        "Activated private-room booking has no quota reservation ledger"
                ));
        if (status != QuotaReservationStatus.CONSUMED) {
            throw DomainException.conflict(
                    "Activated private-room booking has quota reservation status " + status
            );
        }
    }

    private static void requireMatchingCharge(
            ReadPrivateRoomPort.PrivateRoomBookingSource owned,
            BigDecimal paidAmount,
            String currency
    ) {
        if (owned.paidAmount().compareTo(paidAmount) != 0) {
            throw DomainException.conflict(
                    "Paid amount does not match the private-room booking snapshot"
            );
        }
        if (!owned.currency().equals(currency)) {
            throw DomainException.conflict(
                    "Payment currency does not match the private-room booking snapshot"
            );
        }
    }

    private BookingRef requireBooking(long bookingId) {
        return bookingDirectory.findRefsByIds(List.of(bookingId)).stream()
                .findFirst()
                .filter(booking -> booking.id() == bookingId)
                .orElseThrow(() -> DomainException.conflict(
                        "Private-room booking reference no longer exists"
                ));
    }

    private static String normalizeCurrency(String currency) {
        if (currency == null || currency.isBlank()) {
            throw DomainException.validation("currency is required");
        }
        String normalized = currency.trim().toUpperCase(java.util.Locale.ROOT);
        if (normalized.length() != 3) {
            throw DomainException.validation("currency must contain exactly 3 letters");
        }
        return normalized;
    }

    private static PrivateRoomPaidBookingRef toRef(BookingRef booking) {
        return new PrivateRoomPaidBookingRef(
                booking.id(),
                booking.code(),
                booking.status()
        );
    }
}
