package com.gym.privateroom.application.view;

import com.gym.privateroom.domain.PrivateRoomStatus;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record PrivateRoomDetail(
        String code,
        String branchCode,
        String branchName,
        String branchRoomCode,
        String branchRoomName,
        String name,
        Integer capacity,
        BigDecimal hourlyPrice,
        String currency,
        PrivateRoomStatus status,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
}
