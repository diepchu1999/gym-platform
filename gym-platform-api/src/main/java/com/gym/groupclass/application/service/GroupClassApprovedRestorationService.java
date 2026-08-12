package com.gym.groupclass.application.service;

import com.gym.groupclass.api.GroupClassApprovedRestoration;
import com.gym.groupclass.application.port.out.ReadGroupClassPort;
import com.gym.groupclass.application.port.out.WriteGroupClassPort;
import com.gym.shared.error.DomainException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;

@Service
class GroupClassApprovedRestorationService implements GroupClassApprovedRestoration {
    private final ReadGroupClassPort readPort;
    private final WriteGroupClassPort writePort;

    GroupClassApprovedRestorationService(
            ReadGroupClassPort readPort,
            WriteGroupClassPort writePort
    ) {
        this.readPort = readPort;
        this.writePort = writePort;
    }

    @Override
    @Transactional
    public RestorationResult restore(long bookingId, OffsetDateTime restoredAt) {
        ReadGroupClassPort.ClassBookingSource booking = readPort
                .findClassBookingByBookingId(bookingId)
                .orElseThrow(() -> DomainException.conflict(
                        "Group-class booking reference is missing for approved recovery"
                ));
        if (booking.entitlementRestoredAt() != null) {
            return new RestorationResult(false, true);
        }
        if (writePort.claimEntitlementRestoration(bookingId, restoredAt) == 0) {
            return new RestorationResult(false, true);
        }
        if (booking.classPassId() != null
                && writePort.restoreClassPass(booking.classPassId(), restoredAt) == 0) {
            throw DomainException.conflict(
                    "Class pass cannot be restored beyond its total sessions"
            );
        }
        return new RestorationResult(true, false);
    }
}
