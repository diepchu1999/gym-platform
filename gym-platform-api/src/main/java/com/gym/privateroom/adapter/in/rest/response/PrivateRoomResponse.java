package com.gym.privateroom.adapter.in.rest.response;

import com.gym.privateroom.application.view.PrivateRoomDetail;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record PrivateRoomResponse(
        String code,
        String branchCode,
        String branchName,
        String branchRoomCode,
        String branchRoomName,
        String name,
        Integer capacity,
        BigDecimal hourlyPrice,
        String currency,
        String status,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
    public static PrivateRoomResponse fromDomain(PrivateRoomDetail detail) {
        return new PrivateRoomResponse(
                detail.code(),
                detail.branchCode(),
                detail.branchName(),
                detail.branchRoomCode(),
                detail.branchRoomName(),
                detail.name(),
                detail.capacity(),
                detail.hourlyPrice(),
                detail.currency(),
                detail.status().name(),
                detail.createdAt(),
                detail.updatedAt()
        );
    }
}
