package com.gym.pt.application.port.out;

import com.gym.pt.domain.PtSessionPass;
import com.gym.pt.api.PtBookingEnrichmentRef;
import com.gym.pt.api.MemberPtPassEntitlementRef;
import com.gym.pt.domain.TrainerProfileStatus;
import com.gym.pt.domain.TrainerTierStatus;
import com.gym.shared.api.PageResponse;

import java.math.BigDecimal;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ReadPtPort {
    Optional<TrainerProfileSource> findTrainerByCode(String code);

    Optional<TrainerProfileSource> findTrainerByStaffId(long staffId);

    List<TrainerProfileSource> findTrainersByIds(Collection<Long> trainerIds);

    Optional<TrainerTierSource> findTierByCode(String code);

    PageResponse<TrainerTierSource> searchTiers(TierSearchCriteria criteria);

    Optional<PackagePlanTierSource> findPackagePlanTier(long packagePlanId);

    Optional<PtSessionPass> findSessionPassByCode(String code);

    Optional<PtSessionPassProvisioningSource> findSessionPassBySourceOrderId(
            long sourceOrderId
    );

    Optional<PtBookingSource> findPtBookingByBookingId(long bookingId);

    List<PtBookingEnrichmentRef> findBookingRefsByBookingIds(Collection<Long> bookingIds);

    List<MemberPtPassEntitlementRef> findActiveMemberPasses(
            long memberId,
            OffsetDateTime at
    );

    boolean hasCompletedSession(long passId, long trainerId);

    PageResponse<TrainerProfileSource> searchTrainers(TrainerSearchCriteria criteria);

    List<TrainerAvailabilitySource> listAvailability(long trainerId);

    record TrainerSearchCriteria(
            long branchId,
            String keyword,
            TrainerProfileStatus status,
            int pageIndex,
            int size
    ) {
    }

    record TierSearchCriteria(
            String keyword,
            TrainerTierStatus status,
            int pageIndex,
            int size
    ) {
    }

    record TrainerProfileSource(
            long id,
            String code,
            long staffId,
            long branchId,
            long trainerTierId,
            String trainerTierCode,
            String trainerTierName,
            String specialties,
            BigDecimal pricePerSession,
            String currency,
            TrainerProfileStatus status,
            OffsetDateTime createdAt,
            OffsetDateTime updatedAt
    ) {
    }

    record TrainerTierSource(
            long id,
            String code,
            String name,
            String description,
            TrainerTierStatus status,
            int sortOrder,
            OffsetDateTime createdAt,
            OffsetDateTime updatedAt
    ) {
    }

    record PackagePlanTierSource(
            long packagePlanId,
            long trainerTierId,
            String trainerTierCode,
            String trainerTierName,
            OffsetDateTime createdAt,
            OffsetDateTime updatedAt
    ) {
    }

    record PtBookingSource(
            long id,
            long bookingId,
            long trainerId,
            String trainerCode,
            long trainerTierId,
            String trainerTierCode,
            String trainerTierName,
            long ptSessionPassId,
            String ptSessionPassCode,
            long memberId,
            OffsetDateTime completedByTrainerAt,
            OffsetDateTime entitlementRestoredAt,
            OffsetDateTime createdAt
    ) {
    }

    record PtSessionPassProvisioningSource(
            long id,
            String code,
            long memberId,
            long trainerTierId,
            String trainerTierCode,
            int totalSessions,
            int remainingSessions,
            OffsetDateTime validFrom,
            OffsetDateTime validTo,
            String status,
            long sourceOrderId
    ) {
    }

    record TrainerAvailabilitySource(
            long id,
            long trainerId,
            long branchId,
            int dayOfWeek,
            LocalTime startTime,
            LocalTime endTime
    ) {
    }
}
