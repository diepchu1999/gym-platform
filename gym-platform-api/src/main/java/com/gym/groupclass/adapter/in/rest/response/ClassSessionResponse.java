package com.gym.groupclass.adapter.in.rest.response;

import com.gym.groupclass.application.view.ClassSessionDetail;

import java.time.OffsetDateTime;

public record ClassSessionResponse(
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
        String status,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
    public static ClassSessionResponse fromDomain(ClassSessionDetail detail) {
        return new ClassSessionResponse(
                detail.code(),
                detail.classTypeCode(),
                detail.classTypeName(),
                detail.branchCode(),
                detail.branchName(),
                detail.roomCode(),
                detail.roomName(),
                detail.instructorEmployeeCode(),
                detail.instructorName(),
                detail.startTime(),
                detail.endTime(),
                detail.capacity(),
                detail.bookedCount(),
                detail.status().name(),
                detail.createdAt(),
                detail.updatedAt()
        );
    }
}
