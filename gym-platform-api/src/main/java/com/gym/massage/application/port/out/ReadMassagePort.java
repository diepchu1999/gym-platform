package com.gym.massage.application.port.out;

import com.gym.massage.domain.MassageRoomStatus;
import com.gym.massage.api.MassageBookingEnrichmentRef;
import com.gym.shared.api.PageResponse;

import java.math.BigDecimal;
import java.time.LocalTime;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Collection;
import java.util.Optional;

public interface ReadMassagePort {
    Optional<MassageServiceSource> findServiceByCode(String code);

    Optional<MassageServiceSource> findServiceById(long id);

    PageResponse<MassageServiceSource> searchServices(ServiceSearchCriteria criteria);

    Optional<MassageRoomSource> findRoomByCode(String code);

    Optional<MassageRoomSource> findRoomById(long id);

    PageResponse<MassageRoomSource> searchRooms(RoomSearchCriteria criteria);

    List<StaffAvailabilitySource> listStaffAvailability(long staffId, long branchId);

    Optional<WeeklyUsageSource> findWeeklyUsage(long memberId, LocalDate weekStart);

    Optional<MassageBookingSource> findBookingByBookingId(long bookingId);

    List<MassageBookingEnrichmentRef> findBookingRefsByBookingIds(
            Collection<Long> bookingIds
    );

    record ServiceSearchCriteria(
            String keyword,
            Boolean active,
            int pageIndex,
            int size
    ) {
    }

    record RoomSearchCriteria(
            long branchId,
            String keyword,
            MassageRoomStatus status,
            int pageIndex,
            int size
    ) {
    }

    record MassageServiceSource(
            long id,
            String code,
            String name,
            int durationMinutes,
            BigDecimal price,
            String currency,
            boolean active,
            OffsetDateTime createdAt,
            OffsetDateTime updatedAt
    ) {
    }

    record MassageRoomSource(
            long id,
            String code,
            long branchId,
            long branchRoomId,
            String name,
            MassageRoomStatus status,
            OffsetDateTime createdAt,
            OffsetDateTime updatedAt
    ) {
    }

    record StaffAvailabilitySource(
            long id,
            long staffId,
            long branchId,
            int dayOfWeek,
            LocalTime startTime,
            LocalTime endTime
    ) {
    }

    record WeeklyUsageSource(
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

    record MassageBookingSource(
            long id,
            long bookingId,
            long serviceId,
            long roomId,
            long massageStaffId,
            boolean freeQuotaUsed,
            BigDecimal paidAmount,
            Long weeklyUsageId,
            OffsetDateTime freeQuotaRestoredAt,
            Long paymentOrderId,
            String currency,
            OffsetDateTime createdAt
    ) {
    }
}
