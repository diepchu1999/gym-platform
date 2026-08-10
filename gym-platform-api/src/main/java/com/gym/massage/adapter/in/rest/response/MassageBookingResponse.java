package com.gym.massage.adapter.in.rest.response;

import com.gym.massage.application.view.MassageBookingDetail;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record MassageBookingResponse(
        String bookingCode,
        String memberCode,
        String branchCode,
        String serviceCode,
        String serviceName,
        String roomCode,
        String massageStaffEmployeeCode,
        String massageStaffName,
        OffsetDateTime startTime,
        OffsetDateTime endTime,
        String status,
        boolean freeQuotaUsed,
        BigDecimal paidAmount,
        String currency,
        boolean freeQuotaRestored
) {
    public static MassageBookingResponse fromDomain(MassageBookingDetail detail) {
        return new MassageBookingResponse(
                detail.bookingCode(),
                detail.memberCode(),
                detail.branchCode(),
                detail.serviceCode(),
                detail.serviceName(),
                detail.roomCode(),
                detail.massageStaffEmployeeCode(),
                detail.massageStaffName(),
                detail.startTime(),
                detail.endTime(),
                detail.status(),
                detail.freeQuotaUsed(),
                detail.paidAmount(),
                detail.currency(),
                detail.freeQuotaRestored()
        );
    }
}
