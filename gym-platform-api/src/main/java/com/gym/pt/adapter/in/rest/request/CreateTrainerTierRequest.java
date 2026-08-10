package com.gym.pt.adapter.in.rest.request;

public record CreateTrainerTierRequest(
        String name,
        String description,
        Integer sortOrder
) {
}
