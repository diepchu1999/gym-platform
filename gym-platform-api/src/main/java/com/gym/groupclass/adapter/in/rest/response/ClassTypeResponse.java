package com.gym.groupclass.adapter.in.rest.response;

import com.gym.groupclass.application.view.ClassTypeDetail;

import java.time.OffsetDateTime;

public record ClassTypeResponse(
        String code,
        String name,
        String description,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
    public static ClassTypeResponse fromDomain(ClassTypeDetail detail) {
        return new ClassTypeResponse(
                detail.code(),
                detail.name(),
                detail.description(),
                detail.createdAt(),
                detail.updatedAt()
        );
    }
}
