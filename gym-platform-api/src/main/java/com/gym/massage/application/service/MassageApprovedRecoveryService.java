package com.gym.massage.application.service;

import com.gym.massage.api.MassageApprovedRecovery;
import com.gym.massage.application.port.out.ReadMassagePort;
import com.gym.massage.application.port.out.WriteMassagePort;
import com.gym.shared.error.DomainException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.Optional;

@Service
class MassageApprovedRecoveryService implements MassageApprovedRecovery {
    private final ReadMassagePort readPort;
    private final WriteMassagePort writePort;

    MassageApprovedRecoveryService(ReadMassagePort readPort, WriteMassagePort writePort) {
        this.readPort = readPort;
        this.writePort = writePort;
    }

    @Override
    @Transactional
    public RestorationResult restoreQuota(long bookingId, OffsetDateTime restoredAt) {
        ReadMassagePort.MassageBookingSource booking = requireBooking(bookingId);
        if (!booking.freeQuotaUsed() || booking.weeklyUsageId() == null) {
            throw DomainException.conflict(
                    "Approved massage recovery has no free quota to restore"
            );
        }
        if (booking.freeQuotaRestoredAt() != null) {
            return new RestorationResult(false, true);
        }
        WriteMassagePort.QuotaRestoreResult result = writePort.restoreFreeQuota(
                bookingId,
                restoredAt
        );
        if (!result.consistent()) {
            throw DomainException.conflict(
                    "Massage free quota is inconsistent with its booking ledger"
            );
        }
        if (!result.restored()) {
            ReadMassagePort.MassageBookingSource current = requireBooking(bookingId);
            if (current.freeQuotaRestoredAt() != null) {
                return new RestorationResult(false, true);
            }
            throw DomainException.conflict("Massage free quota could not be restored");
        }
        return new RestorationResult(true, false);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<RefundQuote> findRefundQuote(long bookingId) {
        ReadMassagePort.MassageBookingSource booking = requireBooking(bookingId);
        if (booking.paymentOrderId() == null || booking.paidAmount().signum() <= 0) {
            return Optional.empty();
        }
        return Optional.of(new RefundQuote(
                booking.paymentOrderId(),
                booking.paidAmount(),
                booking.currency()
        ));
    }

    private ReadMassagePort.MassageBookingSource requireBooking(long bookingId) {
        return readPort.findBookingByBookingId(bookingId)
                .orElseThrow(() -> DomainException.conflict(
                        "Massage booking reference is missing for approved recovery"
                ));
    }
}
