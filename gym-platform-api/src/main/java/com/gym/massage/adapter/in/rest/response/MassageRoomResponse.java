package com.gym.massage.adapter.in.rest.response;

import com.gym.massage.application.view.MassageRoomDetail;

import java.time.OffsetDateTime;

public record MassageRoomResponse(
        String code,
        String branchCode,
        String branchName,
        String branchRoomCode,
        String branchRoomName,
        String name,
        String status,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
    public static MassageRoomResponse fromDomain(MassageRoomDetail detail) {
        return new MassageRoomResponse(
                detail.code(),
                detail.branchCode(),
                detail.branchName(),
                detail.branchRoomCode(),
                detail.branchRoomName(),
                detail.name(),
                detail.status().name(),
                detail.createdAt(),
                detail.updatedAt()
        );
    }
}
