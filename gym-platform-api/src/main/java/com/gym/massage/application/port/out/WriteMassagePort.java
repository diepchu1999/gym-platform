package com.gym.massage.application.port.out;

import com.gym.massage.domain.MassageAvailabilityWindow;
import com.gym.massage.domain.MassageRoomStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

public interface WriteMassagePort {
    InsertedMassageService insertService(NewMassageService service);

    int updateService(MassageServiceUpdate service);

    InsertedMassageRoom insertRoom(NewMassageRoom room);

    int updateRoom(long roomId, String name);

    int updateRoomStatus(
            long roomId,
            MassageRoomStatus expected,
            MassageRoomStatus target
    );

    Optional<MassageRoomStatus> lockRoom(long roomId);

    void lockAvailabilitySchedule(long staffId, long branchId);

    void replaceStaffAvailability(
            long staffId,
            long branchId,
            List<MassageAvailabilityWindow> availability
    );

    WeeklyUsageBalance upsertWeeklyUsage(
            long memberId,
            LocalDate weekStart,
            int totalFreeCount
    );

    Optional<WeeklyUsageBalance> lockWeeklyUsage(long usageId);

    int consumeFreeQuota(long usageId);

    Optional<ConsumedRecoveryCredit> consumeRecoveryCredit(
            long memberId,
            long bookingId,
            OffsetDateTime eligibleAt,
            OffsetDateTime consumedAt
    );

    InsertedMassageBooking insertBooking(NewMassageBooking booking);

    int claimPaymentOrder(long bookingId, long orderId);

    QuotaRestoreResult restoreFreeQuota(long bookingId, OffsetDateTime restoredAt);

    Optional<GrantedRecoveryCredit> grantRecoveryCredit(
            long bookingId,
            String interruptionCode,
            OffsetDateTime grantedAt,
            OffsetDateTime expiresAt
    );

    record NewMassageService(
            String name,
            int durationMinutes,
            BigDecimal price,
            String currency
    ) {
    }

    record MassageServiceUpdate(
            long id,
            String name,
            int durationMinutes,
            BigDecimal price,
            String currency,
            boolean active
    ) {
    }

    record InsertedMassageService(long id, String code) {
    }

    record NewMassageRoom(long branchId, long branchRoomId, String name) {
    }

    record InsertedMassageRoom(long id, String code) {
    }

    record WeeklyUsageBalance(
            long id,
            long memberId,
            LocalDate weekStart,
            int totalFreeCount,
            int freeUsedCount
    ) {
        public int remaining() {
            return totalFreeCount - freeUsedCount;
        }
    }

    record NewMassageBooking(
            long bookingId,
            long serviceId,
            long roomId,
            long massageStaffId,
            boolean freeQuotaUsed,
            BigDecimal paidAmount,
            Long weeklyUsageId,
            Long recoveryCreditId,
            Long sourceVipMembershipId,
            OffsetDateTime sourceVipValidTo,
            String currency
    ) {
    }

    record InsertedMassageBooking(long id) {
    }

    record QuotaRestoreResult(int claimedRows, int updatedUsages) {
        public boolean restored() {
            return claimedRows == 1 && updatedUsages == 1;
        }

        public boolean consistent() {
            return claimedRows == updatedUsages;
        }
    }

    record ConsumedRecoveryCredit(
            long id,
            String code,
            long sourceVipMembershipId,
            OffsetDateTime sourceVipValidTo
    ) {
    }

    record GrantedRecoveryCredit(long id, String code, OffsetDateTime expiresAt) {
    }
}
