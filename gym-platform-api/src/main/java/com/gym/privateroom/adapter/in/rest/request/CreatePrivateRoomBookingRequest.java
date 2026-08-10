package com.gym.privateroom.adapter.in.rest.request;

public record CreatePrivateRoomBookingRequest(
        String memberCode,
        String branchCode,
        String privateRoomCode,
        String startTime,
        String endTime
) {
}
