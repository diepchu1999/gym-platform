package com.gym.groupclass.adapter.in.rest.request;

public record CreateClassSessionRequest(
        String classTypeCode,
        String branchCode,
        String roomCode,
        String instructorEmployeeCode,
        String startTime,
        String endTime,
        Integer capacity
) {
}
