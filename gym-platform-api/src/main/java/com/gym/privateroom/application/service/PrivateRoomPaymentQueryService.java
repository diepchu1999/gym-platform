package com.gym.privateroom.application.service;

import com.gym.booking.api.BookingDirectory;
import com.gym.booking.api.BookingScheduleRef;
import com.gym.privateroom.api.PrivateRoomPayableBookingRef;
import com.gym.privateroom.api.PrivateRoomPaymentDirectory;
import com.gym.privateroom.application.port.out.ReadPrivateRoomPort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
class PrivateRoomPaymentQueryService implements PrivateRoomPaymentDirectory {
    private static final String BOOKING_TYPE = "PRIVATE_ROOM";

    private final ReadPrivateRoomPort readPort;
    private final BookingDirectory bookingDirectory;

    PrivateRoomPaymentQueryService(
            ReadPrivateRoomPort readPort,
            BookingDirectory bookingDirectory
    ) {
        this.readPort = readPort;
        this.bookingDirectory = bookingDirectory;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<PrivateRoomPayableBookingRef> findPayableByBookingCode(
            String bookingCode
    ) {
        if (bookingCode == null || bookingCode.isBlank()) {
            return Optional.empty();
        }
        return bookingDirectory.findScheduleByCode(bookingCode.trim())
                .flatMap(this::toPayable);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<PrivateRoomPayableBookingRef> findPayableByBookingId(long bookingId) {
        if (bookingId <= 0) {
            return Optional.empty();
        }
        return bookingDirectory.findScheduleById(bookingId)
                .flatMap(this::toPayable);
    }

    private Optional<PrivateRoomPayableBookingRef> toPayable(BookingScheduleRef booking) {
        if (!BOOKING_TYPE.equals(booking.type())) {
            return Optional.empty();
        }
        return readPort.findBookingByBookingId(booking.id())
                .map(owned -> new PrivateRoomPayableBookingRef(
                        booking.id(),
                        booking.code(),
                        owned.memberId(),
                        booking.branchId(),
                        booking.status(),
                        owned.paidAmount(),
                        owned.currency(),
                        owned.paymentHoldExpiresAt(),
                        owned.paymentOrderId()
                ));
    }
}
