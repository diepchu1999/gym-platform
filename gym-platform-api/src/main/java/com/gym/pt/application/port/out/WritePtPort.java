package com.gym.pt.application.port.out;

import com.gym.pt.domain.TrainerAvailabilityWindow;
import com.gym.pt.domain.TrainerProfileStatus;
import com.gym.pt.domain.TrainerTierStatus;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

public interface WritePtPort {
    InsertedTrainerProfile insertTrainer(NewTrainerProfile trainer);

    InsertedTrainerTier insertTier(NewTrainerTier tier);

    int updateTier(TrainerTierUpdate tier);

    void upsertPackagePlanTier(long packagePlanId, long trainerTierId);

    int consumeSessionPass(
            long passId,
            long memberId,
            long trainerTierId,
            long trainerId,
            OffsetDateTime consumedAt
    );

    InsertedPtBooking insertPtBooking(NewPtBooking booking);

    Optional<InsertedPtSessionPass> insertPaidSessionPass(
            NewPaidPtSessionPass sessionPass
    );

    int claimEntitlementRestoration(long bookingId, OffsetDateTime restoredAt);

    int restoreSessionPass(long passId, OffsetDateTime restoredAt);

    int markCompletedByTrainer(long bookingId, OffsetDateTime completedAt);

    int reassignPtBookingTrainer(
            long bookingId,
            long expectedTrainerId,
            long replacementTrainerId,
            long replacementTrainerTierId
    );

    int updateTrainer(TrainerProfileUpdate trainer);

    boolean lockTrainer(long trainerId);

    void replaceAvailability(
            long trainerId,
            long branchId,
            List<TrainerAvailabilityWindow> availability
    );

    record NewTrainerProfile(
            long staffId,
            long branchId,
            long trainerTierId,
            String specialties,
            BigDecimal pricePerSession,
            String currency
    ) {
    }

    record TrainerProfileUpdate(
            long id,
            long trainerTierId,
            String specialties,
            BigDecimal pricePerSession,
            String currency,
            TrainerProfileStatus status
    ) {
    }

    record InsertedTrainerProfile(long id, String code) {
    }

    record NewTrainerTier(String name, String description, int sortOrder) {
    }

    record TrainerTierUpdate(
            long id,
            String name,
            String description,
            TrainerTierStatus status,
            int sortOrder
    ) {
    }

    record InsertedTrainerTier(long id, String code) {
    }

    record NewPtBooking(
            long bookingId,
            long trainerId,
            long ptSessionPassId,
            long trainerTierId,
            int durationMinutes,
            BigDecimal price,
            String currency
    ) {
    }

    record InsertedPtBooking(long id) {
    }

    record NewPaidPtSessionPass(
            long memberId,
            long trainerTierId,
            int totalSessions,
            OffsetDateTime validFrom,
            OffsetDateTime validTo,
            long sourceOrderId
    ) {
    }

    record InsertedPtSessionPass(long id, String code) {
    }
}
