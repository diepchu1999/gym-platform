package com.gym.selfservice.adapter.in.rest.member;

import com.gym.selfservice.application.view.MemberBookingView;

import java.time.OffsetDateTime;

public record MemberBookingResponse(
        String code,
        String type,
        String branchCode,
        String branchName,
        OffsetDateTime startTime,
        OffsetDateTime endTime,
        String status,
        String paymentStatus,
        ServiceResponse service
) {
    static MemberBookingResponse from(MemberBookingView booking) {
        return new MemberBookingResponse(
                booking.code(),
                booking.type(),
                booking.branchCode(),
                booking.branchName(),
                booking.startTime(),
                booking.endTime(),
                booking.status(),
                booking.paymentStatus(),
                ServiceResponse.from(booking.service())
        );
    }

    public record ServiceResponse(
            String primaryCode,
            String primaryName,
            String secondaryCode,
            String secondaryName,
            Integer durationMinutes,
            Boolean quotaUsed
    ) {
        static ServiceResponse from(MemberBookingView.ServiceView service) {
            return new ServiceResponse(
                    service.primaryCode(),
                    service.primaryName(),
                    service.secondaryCode(),
                    service.secondaryName(),
                    service.durationMinutes(),
                    service.quotaUsed()
            );
        }
    }
}
