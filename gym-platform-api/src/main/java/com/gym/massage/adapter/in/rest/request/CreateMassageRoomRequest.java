package com.gym.massage.adapter.in.rest.request;

public record CreateMassageRoomRequest(
        String branchCode,
        String branchRoomCode,
        String name
) {
}
