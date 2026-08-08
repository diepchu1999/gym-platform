package com.gym.massage.application.view;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record MassageBookingDetail(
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
}
