package com.gym.booking.application.port.out;

import com.gym.booking.api.BookingRef;
import com.gym.booking.api.MemberBookingRef;
import com.gym.booking.api.BookingInterruptionRecoveryRef;
import com.gym.booking.api.GroupInterruptionRecoverySummaryRef;
import com.gym.booking.domain.Booking;
import com.gym.booking.domain.BookingActorType;
import com.gym.booking.domain.BookingCancellationOrigin;
import com.gym.booking.domain.BookingEventType;
import com.gym.booking.domain.BookingHoldStatus;
import com.gym.booking.domain.BookingPaymentStatus;
import com.gym.booking.domain.BookingQuotaType;
import com.gym.booking.domain.BookingResourceType;
import com.gym.booking.domain.BookingStatus;
import com.gym.booking.domain.BookingType;
import com.gym.shared.api.PageResponse;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ReadBookingPort {
    Optional<Booking> findByCode(String bookingCode);

    Optional<Booking> findById(long bookingId);

    List<BookingRef> findRefsByIds(Collection<Long> bookingIds);

    List<Booking> lockByIds(Collection<Long> bookingIds);

    Optional<BookingDetailSource> findDetailByCode(String bookingCode);

    Optional<MemberBookingRef> findMemberDetail(long memberId, String bookingCode);

    PageResponse<MemberBookingRef> findMemberPage(long memberId, int pageIndex, int size);

    PageResponse<BookingListSource> search(SearchCriteria criteria);

    List<BookingListSource> calendar(CalendarCriteria criteria);

    List<ResourceSlotSource> listResourceSlots(Collection<Long> bookingIds);

    Optional<HoldSource> findHold(long bookingId);

    List<EventSource> listEvents(long bookingId);

    Optional<BookingInterruptionRecoveryRef> findInterruptionByCode(String interruptionCode);

    List<BookingInterruptionRecoveryRef> findInterruptionsByGroupIncident(
            String incidentCode
    );

    PageResponse<GroupInterruptionRecoverySummaryRef> findGroupInterruptionPage(
            long branchId,
            String approvalStatus,
            int pageIndex,
            int size
    );

    PageResponse<BookingInterruptionRecoveryRef> findInterruptionPage(
            long branchId,
            String approvalStatus,
            int pageIndex,
            int size
    );

    record SearchCriteria(
            long branchId,
            Long memberId,
            BookingType bookingType,
            BookingStatus status,
            OffsetDateTime fromTime,
            OffsetDateTime toTime,
            BookingResourceType resourceType,
            Long resourceId,
            int pageIndex,
            int size
    ) {
    }

    record CalendarCriteria(
            long branchId,
            Long memberId,
            BookingType bookingType,
            BookingStatus status,
            OffsetDateTime fromTime,
            OffsetDateTime toTime,
            BookingResourceType resourceType,
            Long resourceId
    ) {
    }

    record BookingListSource(
            long id,
            String code,
            BookingType type,
            long memberId,
            long branchId,
            OffsetDateTime startTime,
            OffsetDateTime endTime,
            BookingStatus status,
            BookingPaymentStatus paymentStatus,
            OffsetDateTime holdExpiresAt,
            OffsetDateTime createdAt
    ) {
    }

    record BookingDetailSource(
            long id,
            String code,
            BookingType type,
            long memberId,
            long branchId,
            OffsetDateTime startTime,
            OffsetDateTime endTime,
            BookingStatus status,
            BookingPaymentStatus paymentStatus,
            BookingQuotaType usedQuotaType,
            BigDecimal usedQuotaAmount,
            BookingCancellationOrigin cancelledBy,
            String cancellationReason,
            OffsetDateTime customerConfirmationDeadline,
            OffsetDateTime noShowAt,
            OffsetDateTime createdAt,
            OffsetDateTime updatedAt
    ) {
    }

    record ResourceSlotSource(
            long bookingId,
            BookingResourceType resourceType,
            long resourceId,
            OffsetDateTime startTime,
            OffsetDateTime endTime,
            OffsetDateTime releasedAt
    ) {
    }

    record HoldSource(
            OffsetDateTime expiresAt,
            BookingHoldStatus status,
            OffsetDateTime createdAt
    ) {
    }

    record EventSource(
            BookingEventType eventType,
            BookingActorType actorType,
            String note,
            OffsetDateTime createdAt
    ) {
    }
}
