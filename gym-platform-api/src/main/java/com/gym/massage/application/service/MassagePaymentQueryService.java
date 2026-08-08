package com.gym.massage.application.service;

import com.gym.booking.api.BookingDirectory;
import com.gym.booking.api.BookingPaymentRef;
import com.gym.massage.api.MassagePayableBookingRef;
import com.gym.massage.api.MassagePaymentDirectory;
import com.gym.massage.application.port.out.ReadMassagePort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
class MassagePaymentQueryService implements MassagePaymentDirectory {
    private static final String BOOKING_TYPE = "MASSAGE";

    private final ReadMassagePort readPort;
    private final BookingDirectory bookingDirectory;

    MassagePaymentQueryService(
            ReadMassagePort readPort,
            BookingDirectory bookingDirectory
    ) {
        this.readPort = readPort;
        this.bookingDirectory = bookingDirectory;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<MassagePayableBookingRef> findPayableByBookingCode(
            String bookingCode
    ) {
        if (bookingCode == null || bookingCode.isBlank()) {
            return Optional.empty();
        }
        return bookingDirectory.findPaymentRefByCode(bookingCode.trim())
                .flatMap(this::toPayable);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<MassagePayableBookingRef> findPayableByBookingId(long bookingId) {
        if (bookingId <= 0) {
            return Optional.empty();
        }
        return bookingDirectory.findPaymentRefById(bookingId)
                .flatMap(this::toPayable);
    }

    private Optional<MassagePayableBookingRef> toPayable(BookingPaymentRef booking) {
        if (!BOOKING_TYPE.equals(booking.type())) {
            return Optional.empty();
        }
        return readPort.findBookingByBookingId(booking.id())
                .filter(owned -> !owned.freeQuotaUsed())
                .flatMap(owned -> readPort.findServiceById(owned.serviceId())
                        .map(service -> new MassagePayableBookingRef(
                                booking.id(),
                                booking.code(),
                                booking.memberId(),
                                booking.branchId(),
                                booking.status(),
                                booking.paymentStatus(),
                                owned.paidAmount(),
                                owned.currency(),
                                booking.holdExpiresAt(),
                                booking.holdStatus(),
                                owned.paymentOrderId(),
                                service.code(),
                                service.name()
                        )));
    }
}
