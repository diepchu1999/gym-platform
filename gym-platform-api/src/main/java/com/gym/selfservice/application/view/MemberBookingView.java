package com.gym.selfservice.application.view;

import java.time.OffsetDateTime;

public record MemberBookingView(
        String code,
        String type,
        String branchCode,
        String branchName,
        OffsetDateTime startTime,
        OffsetDateTime endTime,
        String status,
        String paymentStatus,
        ServiceView service
) {
    public record ServiceView(
            String primaryCode,
            String primaryName,
            String secondaryCode,
            String secondaryName,
            Integer durationMinutes,
            Boolean quotaUsed
    ) {
    }
}
