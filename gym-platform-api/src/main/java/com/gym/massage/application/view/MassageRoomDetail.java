package com.gym.massage.application.view;

import com.gym.massage.domain.MassageRoomStatus;

import java.time.OffsetDateTime;

public record MassageRoomDetail(
        String code,
        String branchCode,
        String branchName,
        String branchRoomCode,
        String branchRoomName,
        String name,
        MassageRoomStatus status,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
}
