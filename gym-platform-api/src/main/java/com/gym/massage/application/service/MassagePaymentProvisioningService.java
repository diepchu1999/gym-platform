package com.gym.massage.application.service;

import com.gym.booking.api.BookingDirectory;
import com.gym.booking.api.BookingPaymentRef;
import com.gym.booking.api.BookingProvisioning;
import com.gym.booking.api.BookingRef;
import com.gym.massage.api.MassagePaidBookingRef;
import com.gym.massage.api.MassagePaymentProvisioning;
import com.gym.massage.application.port.out.ReadMassagePort;
import com.gym.massage.application.port.out.WriteMassagePort;
import com.gym.messaging.api.OutboxRecorder;
import com.gym.shared.error.DomainException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.Locale;
import java.util.Map;

@Service
class MassagePaymentProvisioningService implements MassagePaymentProvisioning {
    private static final String PENDING_PAYMENT = "PENDING_PAYMENT";
    private static final String CONFIRMED = "CONFIRMED";
    private static final String PAID = "PAID";
    private static final String HELD = "HELD";
    private static final String CONSUMED = "CONSUMED";

    private final ReadMassagePort readPort;
    private final WriteMassagePort writePort;
    private final BookingDirectory bookingDirectory;
    private final BookingProvisioning bookingProvisioning;
    private final OutboxRecorder outboxRecorder;
    private final Clock clock;

    MassagePaymentProvisioningService(
            ReadMassagePort readPort,
            WriteMassagePort writePort,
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
        requirePositiveIds(bookingId, orderId);
        if (writePort.claimPaymentOrder(bookingId, orderId) == 0) {
            throw DomainException.conflict(
                    "Massage booking already has a payment order or is not payable"
            );
        }
    }

    @Override
    @Transactional
    public MassagePaidBookingRef activatePaidBooking(
            long bookingId,
            long orderId,
            BigDecimal paidAmount,
            String currency
    ) {
        requirePositiveIds(bookingId, orderId);
        if (paidAmount == null || paidAmount.signum() <= 0) {
            throw DomainException.validation("paidAmount must be > 0");
        }
        String normalizedCurrency = normalizeCurrency(currency);
        ReadMassagePort.MassageBookingSource owned = readPort
                .findBookingByBookingId(bookingId)
                .orElseThrow(() -> DomainException.validation(
                        "Booking is not owned by the massage module"
                ));
        requirePaidBooking(owned, orderId, paidAmount, normalizedCurrency);
        BookingPaymentRef booking = bookingDirectory.findPaymentRefById(bookingId)
                .orElseThrow(() -> DomainException.conflict(
                        "Massage booking reference no longer exists"
                ));
        if (CONFIRMED.equals(booking.status())) {
            requireAlreadyActivatedState(booking);
            return toRef(booking);
        }
        if (!PENDING_PAYMENT.equals(booking.status())) {
            throw DomainException.conflict(
                    "Massage booking is not awaiting payment (status="
                            + booking.status() + ")"
            );
        }

        OffsetDateTime activatedAt = OffsetDateTime.now(clock);
        requireAwaitingPaymentState(booking, activatedAt);
        BookingRef confirmed = bookingProvisioning.confirmAfterPayment(bookingId);
        outboxRecorder.record(
                "massage_booking",
                owned.id(),
                "MassageBookingPaid",
                Map.of(
                        "eventVersion", 1,
                        "bookingCode", confirmed.code(),
                        "paidAmount", paidAmount,
                        "currency", normalizedCurrency,
                        "activatedAt", activatedAt.toString()
                )
        );
        return new MassagePaidBookingRef(
                confirmed.id(),
                confirmed.code(),
                confirmed.status()
        );
    }

    private static void requireAlreadyActivatedState(BookingPaymentRef booking) {
        if (!PAID.equals(booking.paymentStatus())
                || !CONSUMED.equals(booking.holdStatus())) {
            throw DomainException.conflict(
                    "Confirmed massage booking has inconsistent payment or hold state"
            );
        }
    }

    private static void requireAwaitingPaymentState(
            BookingPaymentRef booking,
            OffsetDateTime activatedAt
    ) {
        if (!PENDING_PAYMENT.equals(booking.paymentStatus())
                || !HELD.equals(booking.holdStatus())
                || booking.holdExpiresAt() == null
                || !booking.holdExpiresAt().isAfter(activatedAt)) {
            throw DomainException.conflict(
                    "Massage booking payment hold is missing, consumed, or expired"
            );
        }
    }

    private static void requirePaidBooking(
            ReadMassagePort.MassageBookingSource owned,
            long orderId,
            BigDecimal paidAmount,
            String currency
    ) {
        if (owned.freeQuotaUsed() || owned.weeklyUsageId() != null) {
            throw DomainException.conflict(
                    "A free massage booking cannot be activated by payment"
            );
        }
        if (owned.paymentOrderId() == null || owned.paymentOrderId() != orderId) {
            throw DomainException.conflict(
                    "Payment order does not own this massage booking"
            );
        }
        if (owned.paidAmount().compareTo(paidAmount) != 0) {
            throw DomainException.conflict(
                    "Paid amount does not match the massage booking snapshot"
            );
        }
        if (!owned.currency().equals(currency)) {
            throw DomainException.conflict(
                    "Payment currency does not match the massage booking snapshot"
            );
        }
    }

    private static void requirePositiveIds(long bookingId, long orderId) {
        if (bookingId <= 0 || orderId <= 0) {
            throw DomainException.validation("bookingId and orderId must be > 0");
        }
    }

    private static String normalizeCurrency(String currency) {
        if (currency == null || currency.isBlank()) {
            throw DomainException.validation("currency is required");
        }
        String normalized = currency.trim().toUpperCase(Locale.ROOT);
        if (!normalized.matches("^[A-Z]{3}$")) {
            throw DomainException.validation("currency must contain exactly 3 letters");
        }
        return normalized;
    }

    private static MassagePaidBookingRef toRef(BookingPaymentRef booking) {
        return new MassagePaidBookingRef(
                booking.id(),
                booking.code(),
                booking.status()
        );
    }
}
