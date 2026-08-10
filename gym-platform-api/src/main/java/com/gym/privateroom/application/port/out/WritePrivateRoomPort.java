package com.gym.privateroom.application.port.out;

import com.gym.privateroom.domain.PrivateRoomStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Optional;

public interface WritePrivateRoomPort {
    InsertedPrivateRoom insert(NewPrivateRoom room);

    int update(PrivateRoomUpdate room);

    int updateStatus(long id, PrivateRoomStatus expected, PrivateRoomStatus target);

    Optional<PrivateRoomStatus> lockRoom(long id);

    QuotaBalance upsertQuota(long memberId, LocalDate yearMonth, int totalMinutes);

    Optional<QuotaBalance> lockQuota(long quotaId);

    QuotaCleanupResult releaseExpiredReservationsForQuota(
            long quotaId,
            OffsetDateTime releasedAt
    );

    QuotaCleanupResult releaseNextExpiredReservationBatch(
            OffsetDateTime releasedAt,
            int batchSize
    );

    int consumeQuota(long quotaId, int minutes);

    int reserveQuota(long quotaId, int minutes);

    void insertReservation(NewQuotaReservation reservation);

    InsertedPrivateRoomBooking insertBooking(NewPrivateRoomBooking booking);

    int claimPaymentOrder(long bookingId, long orderId);

    QuotaMoveResult releaseHeldReservation(long bookingId, OffsetDateTime releasedAt);

    QuotaMoveResult consumeHeldReservation(long bookingId, OffsetDateTime consumedAt);

    QuotaMoveResult restoreUsedQuota(long bookingId, OffsetDateTime restoredAt);

    record NewPrivateRoom(
            long branchId,
            long branchRoomId,
            String name,
            Integer capacity,
            BigDecimal hourlyPrice,
            String currency
    ) {
    }

    record PrivateRoomUpdate(
            long id,
            String name,
            Integer capacity,
            BigDecimal hourlyPrice,
            String currency
    ) {
    }

    record InsertedPrivateRoom(long id, String code) {
    }

    record QuotaBalance(
            long id,
            long memberId,
            LocalDate yearMonth,
            int totalMinutes,
            int usedMinutes,
            int reservedMinutes
    ) {
        public int availableMinutes() {
            return totalMinutes - usedMinutes - reservedMinutes;
        }
    }

    record NewQuotaReservation(
            long bookingId,
            long quotaId,
            int reservedMinutes,
            OffsetDateTime expiresAt
    ) {
    }

    record NewPrivateRoomBooking(
            long bookingId,
            long privateRoomId,
            long memberId,
            Long quotaId,
            int durationMinutes,
            int quotaMinutes,
            int paidMinutes,
            BigDecimal paidAmount,
            BigDecimal hourlyPriceSnapshot,
            String currency,
            OffsetDateTime paymentHoldExpiresAt
    ) {
    }

    record InsertedPrivateRoomBooking(long id) {
    }

    record QuotaCleanupResult(
            int releasedReservations,
            int releasedMinutes,
            int affectedQuotas,
            int updatedQuotas
    ) {
        public boolean consistent() {
            return affectedQuotas == updatedQuotas;
        }
    }

    record QuotaMoveResult(int claimedRows, int updatedQuotas) {
        public boolean moved() {
            return claimedRows == 1 && updatedQuotas == 1;
        }

        public boolean consistent() {
            return claimedRows == updatedQuotas;
        }
    }
}
