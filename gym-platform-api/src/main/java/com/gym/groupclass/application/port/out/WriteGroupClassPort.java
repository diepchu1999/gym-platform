package com.gym.groupclass.application.port.out;

import com.gym.groupclass.domain.ClassSessionPeriod;

import java.time.OffsetDateTime;
import java.util.Optional;

public interface WriteGroupClassPort {
    InsertedClassType insertType(NewClassType type);

    InsertedClassSession insertSession(NewClassSession session);

    int openSession(String sessionCode);

    int startSession(String sessionCode);

    int completeSession(String sessionCode);

    int cancelEmptySession(String sessionCode);

    Optional<InsertedClassIncident> insertIncident(NewClassIncident incident);

    int abortSession(String sessionCode);

    void lockTrialEntitlement(long memberId);

    int consumeClassPass(
            long passId,
            long memberId,
            long classTypeId,
            OffsetDateTime consumedAt
    );

    int incrementSessionBookingCount(long sessionId);

    InsertedClassBooking insertClassBooking(NewClassBooking booking);

    Optional<InsertedClassPass> insertPaidClassPass(NewPaidClassPass classPass);

    int claimEntitlementRestoration(long bookingId, OffsetDateTime restoredAt);

    int restoreClassPass(long passId, OffsetDateTime restoredAt);

    int decrementSessionBookingCount(long sessionId);

    record NewClassType(String name, String description) {
    }

    record InsertedClassType(long id, String code) {
    }

    record NewClassSession(
            long classTypeId,
            long branchId,
            long roomId,
            long instructorId,
            ClassSessionPeriod period,
            int capacity
    ) {
    }

    record InsertedClassSession(long id, String code) {
    }

    record NewClassIncident(
            long classSessionId,
            long branchId,
            String reason,
            long createdByStaffId,
            OffsetDateTime occurredAt
    ) {
    }

    record InsertedClassIncident(long id, String code) {
    }

    record NewClassBooking(
            long bookingId,
            long classSessionId,
            long memberId,
            Long classPassId
    ) {
    }

    record InsertedClassBooking(long id, OffsetDateTime createdAt) {
    }

    record NewPaidClassPass(
            long memberId,
            int totalSessions,
            OffsetDateTime validFrom,
            OffsetDateTime validTo,
            long sourceOrderId
    ) {
    }

    record InsertedClassPass(long id, String code) {
    }
}
