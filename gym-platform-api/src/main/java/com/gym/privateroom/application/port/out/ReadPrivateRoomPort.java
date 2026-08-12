package com.gym.privateroom.application.port.out;

import com.gym.privateroom.domain.PrivateRoomStatus;
import com.gym.privateroom.api.PrivateRoomBookingEnrichmentRef;
import com.gym.privateroom.domain.QuotaReservationStatus;
import com.gym.shared.api.PageResponse;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.Collection;
import java.util.List;

public interface ReadPrivateRoomPort {
    Optional<PrivateRoomSource> findByCode(String code);

    Optional<PrivateRoomSource> findById(long id);

    PageResponse<PrivateRoomSource> search(SearchCriteria criteria);

    Optional<PrivateRoomBookingSource> findBookingByBookingId(long bookingId);

    List<PrivateRoomBookingEnrichmentRef> findBookingRefsByBookingIds(
            Collection<Long> bookingIds
    );

    Optional<QuotaSource> findQuota(long memberId, java.time.LocalDate month);

    Optional<QuotaReservationSource> findReservationByBookingId(long bookingId);

    record SearchCriteria(
            long branchId,
            String keyword,
            PrivateRoomStatus status,
            int pageIndex,
            int size
    ) {
    }

    record PrivateRoomSource(
            long id,
            String code,
            long branchId,
            long branchRoomId,
            String name,
            Integer capacity,
            BigDecimal hourlyPrice,
            String currency,
            PrivateRoomStatus status,
            OffsetDateTime createdAt,
            OffsetDateTime updatedAt
    ) {
    }

    record PrivateRoomBookingSource(
            long id,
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
            OffsetDateTime paymentHoldExpiresAt,
            Long paymentOrderId,
            OffsetDateTime quotaRestoredAt,
            OffsetDateTime createdAt
    ) {
    }

    record QuotaReservationSource(
            long id,
            long bookingId,
            long quotaId,
            int reservedMinutes,
            OffsetDateTime expiresAt,
            QuotaReservationStatus status,
            OffsetDateTime consumedAt,
            OffsetDateTime releasedAt
    ) {
    }

    record QuotaSource(
            int totalMinutes,
            int usedMinutes,
            int reservedMinutes
    ) {
    }
}
