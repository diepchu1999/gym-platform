package com.gym.pt.application.service;

import com.gym.pt.api.PtApprovedRestoration;
import com.gym.pt.application.port.out.ReadPtPort;
import com.gym.pt.application.port.out.WritePtPort;
import com.gym.shared.error.DomainException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;

@Service
class PtApprovedRestorationService implements PtApprovedRestoration {
    private final ReadPtPort readPort;
    private final WritePtPort writePort;

    PtApprovedRestorationService(ReadPtPort readPort, WritePtPort writePort) {
        this.readPort = readPort;
        this.writePort = writePort;
    }

    @Override
    @Transactional
    public RestorationResult restore(long bookingId, OffsetDateTime restoredAt) {
        ReadPtPort.PtBookingSource booking = readPort.findPtBookingByBookingId(bookingId)
                .orElseThrow(() -> DomainException.conflict(
                        "PT booking reference is missing for approved recovery"
                ));
        if (booking.entitlementRestoredAt() != null) {
            return new RestorationResult(false, true);
        }
        if (writePort.claimEntitlementRestoration(bookingId, restoredAt) == 0) {
            return new RestorationResult(false, true);
        }
        if (writePort.restoreSessionPass(booking.ptSessionPassId(), restoredAt) == 0) {
            throw DomainException.conflict(
                    "PT session pass cannot be restored beyond its total sessions"
            );
        }
        return new RestorationResult(true, false);
    }
}
