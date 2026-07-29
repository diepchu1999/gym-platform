package com.gym.checkin.adapter.in.rest.request;

public record ScanCheckinRequest(
        String nonce,
        String branchCode,
        String deviceId
) {
}
