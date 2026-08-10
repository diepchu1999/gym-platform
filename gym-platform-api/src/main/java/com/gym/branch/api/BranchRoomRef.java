package com.gym.branch.api;

public record BranchRoomRef(
        long id,
        long branchId,
        String branchCode,
        String code,
        String name,
        String roomType,
        String status,
        Integer capacity
) {
}
