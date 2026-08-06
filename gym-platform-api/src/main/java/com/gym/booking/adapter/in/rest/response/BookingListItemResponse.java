package com.gym.booking.adapter.in.rest.response;

import com.gym.booking.application.view.BookingListItem;

import java.time.OffsetDateTime;
import java.util.List;

public record BookingListItemResponse(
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
        List<BookingResourceResponse> resources,
        OffsetDateTime holdExpiresAt,
        OffsetDateTime createdAt
) {
    public static BookingListItemResponse fromDomain(BookingListItem item) {
        return new BookingListItemResponse(
                item.bookingCode(),
                item.bookingType().name(),
                item.memberCode(),
                item.memberName(),
                item.branchCode(),
                item.branchName(),
                item.startTime(),
                item.endTime(),
                item.status().name(),
                item.paymentStatus() == null ? null : item.paymentStatus().name(),
                item.resources().stream().map(BookingResourceResponse::fromDomain).toList(),
                item.holdExpiresAt(),
                item.createdAt()
        );
    }
}
