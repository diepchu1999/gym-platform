package com.gym.massage.adapter.in.rest.request;

public record CreateMassageBookingRequest(
        String memberCode,
        String branchCode,
        String serviceCode,
        String roomCode,
        String massageStaffEmployeeCode,
        String startTime
) {
}
