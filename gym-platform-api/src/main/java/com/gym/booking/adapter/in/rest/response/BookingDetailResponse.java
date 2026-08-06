package com.gym.booking.adapter.in.rest.response;

import com.gym.booking.application.view.BookingDetail;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

public record BookingDetailResponse(
        String bookingCode,
        String bookingType,
        String memberCode,
        String memberName,
        String branchCode,
        String branchName,
        OffsetDateTime startTime,
        OffsetDateTime endTime,
        String status,
        String paymentStatus,
        String usedQuotaType,
        BigDecimal usedQuotaAmount,
        String cancelledBy,
        String cancellationReason,
        OffsetDateTime customerConfirmationDeadline,
        OffsetDateTime noShowAt,
        List<BookingResourceResponse> resources,
        HoldResponse hold,
        List<EventResponse> events,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
    public static BookingDetailResponse fromDomain(BookingDetail detail) {
        return new BookingDetailResponse(
                detail.bookingCode(),
                detail.bookingType().name(),
                detail.memberCode(),
                detail.memberName(),
                detail.branchCode(),
                detail.branchName(),
                detail.startTime(),
                detail.endTime(),
                detail.status().name(),
                detail.paymentStatus() == null ? null : detail.paymentStatus().name(),
                detail.usedQuotaType() == null ? null : detail.usedQuotaType().name(),
                detail.usedQuotaAmount(),
                detail.cancelledBy() == null ? null : detail.cancelledBy().name(),
                detail.cancellationReason(),
                detail.customerConfirmationDeadline(),
                detail.noShowAt(),
                detail.resources().stream().map(BookingResourceResponse::fromDomain).toList(),
                detail.hold() == null ? null : new HoldResponse(
                        detail.hold().expiresAt(),
                        detail.hold().status().name(),
                        detail.hold().createdAt()
                ),
                detail.events().stream()
                        .map(event -> new EventResponse(
                                event.eventType().name(),
                                event.actorType() == null ? null : event.actorType().name(),
                                event.note(),
                                event.createdAt()
                        ))
                        .toList(),
                detail.createdAt(),
                detail.updatedAt()
        );
    }

    public record HoldResponse(
            OffsetDateTime expiresAt,
            String status,
            OffsetDateTime createdAt
    ) {
    }

    public record EventResponse(
            String eventType,
            String actorType,
            String note,
            OffsetDateTime createdAt
    ) {
    }
}
