package com.gym.privateroom.application.service;

import com.gym.privateroom.api.PrivateRoomApprovedRecovery;
import com.gym.privateroom.application.port.out.ReadPrivateRoomPort;
import com.gym.privateroom.application.port.out.WritePrivateRoomPort;
import com.gym.shared.error.DomainException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.Optional;

@Service
class PrivateRoomApprovedRecoveryService implements PrivateRoomApprovedRecovery {
    private final ReadPrivateRoomPort readPort;
    private final WritePrivateRoomPort writePort;

    PrivateRoomApprovedRecoveryService(
            ReadPrivateRoomPort readPort,
            WritePrivateRoomPort writePort
    ) {
        this.readPort = readPort;
        this.writePort = writePort;
    }

    @Override
    @Transactional
    public RestorationResult restoreQuota(long bookingId, OffsetDateTime restoredAt) {
        ReadPrivateRoomPort.PrivateRoomBookingSource booking = requireBooking(bookingId);
        if (booking.quotaId() == null || booking.quotaMinutes() == 0) {
            throw DomainException.conflict(
                    "Approved private-room recovery has no quota entitlement to restore"
            );
        }
        if (booking.quotaRestoredAt() != null) {
            return new RestorationResult(false, true);
        }
        WritePrivateRoomPort.QuotaMoveResult result = writePort.restoreUsedQuota(
                bookingId,
                restoredAt
        );
        if (!result.consistent()) {
            throw DomainException.conflict(
                    "Private-room used quota is inconsistent with its booking ledger"
            );
        }
        if (!result.moved()) {
            ReadPrivateRoomPort.PrivateRoomBookingSource current = requireBooking(bookingId);
            if (current.quotaRestoredAt() != null) {
                return new RestorationResult(false, true);
            }
            throw DomainException.conflict("Private-room quota could not be restored");
        }
        return new RestorationResult(true, false);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<RefundQuote> findRefundQuote(long bookingId) {
        ReadPrivateRoomPort.PrivateRoomBookingSource booking = requireBooking(bookingId);
        if (booking.paymentOrderId() == null || booking.paidAmount().signum() <= 0) {
            return Optional.empty();
        }
        return Optional.of(new RefundQuote(
                booking.paymentOrderId(),
                booking.paidAmount(),
                booking.currency()
        ));
    }

    private ReadPrivateRoomPort.PrivateRoomBookingSource requireBooking(long bookingId) {
        return readPort.findBookingByBookingId(bookingId)
                .orElseThrow(() -> DomainException.conflict(
                        "Private-room booking reference is missing for approved recovery"
                ));
    }
}
