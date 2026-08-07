package com.gym.groupclass.application.view;

import com.gym.groupclass.domain.ClassSessionStatus;

import java.time.OffsetDateTime;

public record ClassSessionDetail(
        String code,
        String classTypeCode,
        String classTypeName,
        String branchCode,
        String branchName,
        String roomCode,
        String roomName,
        String instructorEmployeeCode,
        String instructorName,
        OffsetDateTime startTime,
        OffsetDateTime endTime,
        int capacity,
        int bookedCount,
        ClassSessionStatus status,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
}
