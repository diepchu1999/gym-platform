package com.gym.groupclass.adapter.in.rest.request;

public record CreateClassTypeRequest(
        String branchCode,
        String name,
        String description
) {
}
