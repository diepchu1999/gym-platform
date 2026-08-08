package com.gym.massage.adapter.in.rest.response;

import com.gym.massage.application.view.MassageServiceDetail;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record MassageServiceResponse(
        String code,
        String name,
        int durationMinutes,
        BigDecimal price,
        String currency,
        boolean active,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
    public static MassageServiceResponse fromDomain(MassageServiceDetail detail) {
        return new MassageServiceResponse(
                detail.code(),
                detail.name(),
                detail.durationMinutes(),
                detail.price(),
                detail.currency(),
                detail.active(),
                detail.createdAt(),
                detail.updatedAt()
        );
    }
}
