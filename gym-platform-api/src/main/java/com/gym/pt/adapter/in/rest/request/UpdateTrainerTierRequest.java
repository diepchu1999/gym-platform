package com.gym.pt.adapter.in.rest.request;

public record UpdateTrainerTierRequest(
        String name,
        String description,
        String status,
        Integer sortOrder
) {
}
