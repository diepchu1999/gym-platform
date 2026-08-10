package com.gym.privateroom.adapter.in.rest.response;

import com.gym.privateroom.application.view.PrivateRoomBookingDetail;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record PrivateRoomBookingResponse(
        String bookingCode,
        String memberCode,
        String privateRoomCode,
        String branchCode,
        OffsetDateTime startTime,
        OffsetDateTime endTime,
        String status,
        int durationMinutes,
        int quotaMinutes,
        int paidMinutes,
        BigDecimal paidAmount,
        BigDecimal hourlyPriceSnapshot,
        String currency,
        OffsetDateTime paymentHoldExpiresAt,
        String quotaReservationStatus
) {
    public static PrivateRoomBookingResponse fromDomain(PrivateRoomBookingDetail detail) {
        return new PrivateRoomBookingResponse(
                detail.bookingCode(),
                detail.memberCode(),
                detail.privateRoomCode(),
                detail.branchCode(),
                detail.startTime(),
                detail.endTime(),
                detail.status(),
                detail.durationMinutes(),
                detail.quotaMinutes(),
                detail.paidMinutes(),
                detail.paidAmount(),
                detail.hourlyPriceSnapshot(),
                detail.currency(),
                detail.paymentHoldExpiresAt(),
                detail.quotaReservationStatus()
        );
    }
}
